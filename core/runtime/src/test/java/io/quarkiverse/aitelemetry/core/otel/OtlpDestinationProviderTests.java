package io.quarkiverse.aitelemetry.core.otel;

import static io.quarkiverse.aitelemetry.core.otel.OtlpDestinationTests.exampleDestinationBuilder;
import static java.util.concurrent.TimeUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.LinkedBlockingQueue;

import org.jboss.logmanager.Level;
import org.jboss.logmanager.Logger;
import org.jboss.logmanager.formatters.PatternFormatter;
import org.jboss.logmanager.handlers.QueueHandler;
import org.junit.jupiter.api.AutoClose;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Isolated;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import io.opentelemetry.api.baggage.Baggage;
import io.opentelemetry.context.Context;
import io.opentelemetry.sdk.common.CompletableResultCode;
import io.opentelemetry.sdk.trace.ReadWriteSpan;
import io.opentelemetry.sdk.trace.SdkTracerProvider;
import io.opentelemetry.sdk.trace.SpanProcessor;
import io.opentelemetry.sdk.trace.export.BatchSpanProcessor;
import io.quarkus.arc.SyntheticCreationalContext;
import io.quarkus.opentelemetry.runtime.config.runtime.OTelRuntimeConfig;
import io.quarkus.tls.TlsConfigurationRegistry;
import io.vertx.core.Vertx;

@Isolated
class OtlpDestinationProviderTests {
    private static final String PROCESSOR = "io.quarkiverse.aitelemetry.core.otel.processor";
    private static final String TRANSPORT = "io.quarkiverse.aitelemetry.core.otel.transport";

    @AutoClose
    final QueueHandler logs = new QueueHandler();
    @AutoClose
    final AutoCloseable processorCapture = captureLogs(PROCESSOR);
    @AutoClose
    final AutoCloseable transportCapture = captureLogs(TRANSPORT);

    @Test
    void disabledSdkSkipsDestinationCreationAndAllTransportLookups() {
        var context = creationContext(true);
        var creator = new OtlpDestinationProvider() {
            @Override
            protected OtlpDestination createDestination(SyntheticCreationalContext<SpanProcessor> context) {
                throw new AssertionError("The disabled SDK must not request a destination");
            }
        };
        var span = mock(ReadWriteSpan.class);

        try (var processor = creator.create(context)) {
            assertThat(processor)
                    .returns(false, SpanProcessor::isStartRequired)
                    .returns(false, SpanProcessor::isEndRequired);
            processor.onStart(Context.root(), span);
            processor.onEnd(span);
            assertThat(processor.forceFlush())
                    .returns(true, CompletableResultCode::isSuccess);
            assertThat(processor.shutdown())
                    .returns(true, CompletableResultCode::isSuccess);
        }

        verify(context)
                .getInjectedReference(OTelRuntimeConfig.class);
        verifyNoMoreInteractions(context);
        verifyNoInteractions(span);
        assertThat(logs.getQueue())
                .isEmpty();
    }

    @ParameterizedTest
    @ValueSource(ints = { 200, 400 })
    void exportsThroughTheRegisteredProviderAndLeavesSharedVertxRunning(int status) throws Exception {
        var vertx = Vertx.vertx();
        try {
            var requests = new LinkedBlockingQueue<String>();
            var baseUri = startReceiver(vertx, requests, status);
            var context = activeCreationContext(vertx, baseUri);

            exportSpansAndShutDown(context);

            verify(context)
                    .getInjectedReference(URI.class);
            assertThat(requests)
                    .singleElement()
                    .asString()
                    .contains("chat-operation")
                    .doesNotContain("unrelated-operation", "secret-conversation");
            var running = new CompletableFuture<Boolean>();
            vertx.runOnContext(ignored -> running.complete(true));
            assertThat(running.get(10, SECONDS))
                    .isTrue();
            assertProviderDiagnostics(status, baseUri);
        } finally {
            vertx.close()
                    .toCompletionStage()
                    .toCompletableFuture()
                    .get(10, SECONDS);
        }
    }

    @Test
    void reportsShutdownFailureWithoutTheExceptionOrItsMessage() {
        var delegate = mock(BatchSpanProcessor.class);
        var pending = new CompletableResultCode();
        when(delegate.shutdown())
                .thenReturn(pending);

        try (var processor = new OtlpSpanProcessor("east", delegate)) {
            var result = processor.shutdown();
            assertThat(logs.getQueueAsStrings())
                    .noneMatch(message -> message.startsWith("WARN"));
            var failure = new IllegalStateException("secret credential");
            pending.failExceptionally(failure);
            assertThat(result)
                    .isSameAs(pending)
                    .returns(false, CompletableResultCode::isSuccess)
                    .returns(failure, CompletableResultCode::getFailureThrowable);
        }

        assertThat(logs.getQueue())
                .allSatisfy(record -> assertThat(record.getThrown())
                        .isNull());
        assertThat(logs.getQueueAsStrings())
                .allSatisfy(message -> assertThat(message)
                        .doesNotContain("secret"))
                .filteredOn(message -> message.startsWith("WARN"))
                .containsExactly("WARN %s Failed to shut down the east OTLP span processor".formatted(PROCESSOR));
    }

    private static URI startReceiver(Vertx vertx, LinkedBlockingQueue<String> requests, int status) throws Exception {
        var receiver = vertx.createHttpServer()
                .requestHandler(request -> request.body()
                        .onSuccess(body -> {
                            requests.add(body.toString(StandardCharsets.ISO_8859_1));
                            request.response()
                                    .setStatusCode(status)
                                    .end();
                        }))
                .listen(0, "127.0.0.1")
                .toCompletionStage()
                .toCompletableFuture()
                .get(10, SECONDS);
        return URI.create("http://127.0.0.1:%d".formatted(receiver.actualPort()));
    }

    private static SyntheticCreationalContext<SpanProcessor> activeCreationContext(Vertx vertx, URI baseUri) {
        var context = creationContext(false);
        when(context.getParams())
                .thenReturn(Map.of("providerName", "west"));
        when(context.getInjectedReference(URI.class))
                .thenReturn(baseUri);
        when(context.getInjectedReference(Vertx.class))
                .thenReturn(vertx);
        when(context.getInjectedReference(TlsConfigurationRegistry.class))
                .thenReturn(mock(TlsConfigurationRegistry.class));
        return context;
    }

    private static void exportSpansAndShutDown(SyntheticCreationalContext<SpanProcessor> context) {
        var processor = new ExampleDestinationProvider().create(context);
        try (var provider = SdkTracerProvider.builder()
                .addSpanProcessor(processor)
                .build()) {
            var parent = Baggage.builder()
                    .put("gen_ai.conversation.id", "secret-conversation")
                    .build()
                    .storeInContext(Context.root());
            var tracer = provider.get("example");
            tracer.spanBuilder("unrelated-operation")
                    .setNoParent()
                    .startSpan()
                    .end();
            tracer.spanBuilder("chat-operation")
                    .setParent(parent)
                    .setAttribute("gen_ai.operation.name", "chat")
                    .startSpan()
                    .end();

            assertThat(provider.forceFlush()
                    .join(10, SECONDS))
                    .returns(true, CompletableResultCode::isSuccess);
            assertThat(provider.shutdown()
                    .join(10, SECONDS))
                    .returns(true, CompletableResultCode::isSuccess);
        }
    }

    private void assertProviderDiagnostics(int status, URI baseUri) {
        assertThat(logs.getQueue())
                .allSatisfy(record -> assertThat(record.getThrown())
                        .isNull());
        assertThat(logs.getQueueAsStrings())
                .allSatisfy(message -> assertThat(message)
                        .contains("west")
                        .doesNotContain("secret", "Authorization"))
                .contains("DEBUG %s Initialized the west OTLP span processor".formatted(PROCESSOR),
                        "DEBUG %s Shutting down the west OTLP span processor".formatted(PROCESSOR));
        if (status == 400) {
            assertThat(logs.getQueueAsStrings())
                    .filteredOn(message -> message.startsWith("WARN"))
                    .containsExactly(
                            "WARN %s Failed to export 1 span(s) to west at %s/v1/traces: server responded with HTTP 400"
                                    .formatted(TRANSPORT, baseUri));
        } else {
            assertThat(logs.getQueueAsStrings())
                    .noneMatch(message -> message.startsWith("WARN"));
        }
    }

    @SuppressWarnings("unchecked")
    private static SyntheticCreationalContext<SpanProcessor> creationContext(boolean isSdkDisabled) {
        var config = mock(OTelRuntimeConfig.class);
        when(config.sdkDisabled())
                .thenReturn(isSdkDisabled);
        SyntheticCreationalContext<SpanProcessor> context = mock(SyntheticCreationalContext.class);
        when(context.getInjectedReference(OTelRuntimeConfig.class))
                .thenReturn(config);
        return context;
    }

    private AutoCloseable captureLogs(String category) {
        var logger = Logger.getLogger(category);
        var previousLevel = logger.getLevel();
        logs.setFormatter(new PatternFormatter("%p %c %s"));
        logger.addHandler(logs);
        logger.setLevel(Level.DEBUG);
        return () -> {
            logger.removeHandler(logs);
            logger.setLevel(previousLevel);
        };
    }

    private static final class ExampleDestinationProvider extends OtlpDestinationProvider {
        @Override
        protected OtlpDestination createDestination(SyntheticCreationalContext<SpanProcessor> context) {
            return exampleDestinationBuilder()
                    .baseUri(context.getInjectedReference(URI.class))
                    .signalPath("v1/traces?token=secret-query")
                    .headers(Map.of("Authorization", "Basic secret-header"))
                    .build();
        }
    }
}
