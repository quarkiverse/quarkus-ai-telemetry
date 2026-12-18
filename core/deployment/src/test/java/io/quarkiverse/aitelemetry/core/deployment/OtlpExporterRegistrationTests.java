package io.quarkiverse.aitelemetry.core.deployment;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.LinkedBlockingQueue;

import jakarta.inject.Inject;

import org.eclipse.microprofile.config.ConfigProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.BeforeParameterizedClassInvocation;
import org.junit.jupiter.params.Parameter;
import org.junit.jupiter.params.ParameterizedClass;
import org.junit.jupiter.params.provider.CsvSource;

import com.sun.net.httpserver.HttpServer;

import io.opentelemetry.api.baggage.Baggage;
import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Context;
import io.opentelemetry.sdk.trace.ReadableSpan;
import io.opentelemetry.sdk.trace.SpanProcessor;
import io.quarkus.arc.All;
import io.quarkus.test.QuarkusExtensionTest;

@ParameterizedClass(name = "additional={0}, standard={1}, propagation={2}, capture={3}, langchain4j={4}")
@CsvSource({
        "2, false, true, true, true",
        "1, true, true, true, true",
        "0, true, true, true, true",
        "1, false, false, true, true",
        "1, false, true, false, true",
        "0, false, false, true, true",
        "1, false, true, true, false"
})
class OtlpExporterRegistrationTests extends BaseAiTelemetryTests {
    private static final AttributeKey<String> ID = AttributeKey.stringKey("gen_ai.conversation.id");

    @RegisterExtension
    static final QuarkusExtensionTest extension = new QuarkusExtensionTest()
            .withApplicationRoot(archive -> ExampleExporters.addProviderClasses(archive));

    @Parameter(0)
    int additional;
    @Parameter(1)
    boolean standard;
    @Parameter(2)
    boolean propagation;
    @Parameter(3)
    boolean capture;
    @Parameter(4)
    boolean hasLangChain4j;

    @Inject
    @All
    List<SpanProcessor> processors;

    @Inject
    Tracer tracer;

    @BeforeParameterizedClassInvocation
    static void configureExporters(int additional, boolean standard, boolean propagation, boolean capture,
            boolean hasLangChain4j) throws IOException {
        var requests = additional + (standard ? 1 : 0);
        try (var socket = new ServerSocket(0)) {
            extension.resetForParameterizedClass()
                    .overrideConfigKey(ExampleProvider.BASE_URL_KEY, "http://127.0.0.1:%d".formatted(socket.getLocalPort()))
                    .overrideConfigKey("quarkus.otel.traces.sampler", "always_on")
                    .overrideConfigKey("quarkus.otel.exporter.otlp.enabled", Boolean.toString(standard))
                    .overrideConfigKey("quarkus.ai-telemetry.otel.enabled", "false")
                    .overrideConfigKey("quarkus.ai-telemetry.langchain4j.tracing.defaults-enabled", Boolean.toString(capture))
                    .overrideRuntimeConfigKey("quarkus.otel.bsp.schedule.delay", "200ms")
                    .addBuildChainCustomizer(chain -> {
                        ExampleExporters.registerAdditional(chain, "east", additional >= 1);
                        ExampleExporters.registerAdditional(chain, "west", additional == 2);
                        ExampleExporters.registerDefault(chain, "standard", standard);
                        ExampleExporters.registerDefault(chain, "disabled", false);
                        ExampleExporters.verifyDefaultBuilders(chain, standard ? 1 : 0);
                        registerCaptureConsumer(chain, requests, (capture && hasLangChain4j && (requests > 0)) ? 1 : 0);
                    });
            if (!hasLangChain4j) {
                extension.setExcludedDependencies(Set.of(LANGCHAIN4J, LANGCHAIN4J_DEPLOYMENT));
            }
            if (!propagation && (requests > 0)) {
                extension.overrideConfigKey("quarkus.ai-telemetry.otel.propagate-conversation-id", "false");
            }
        }
    }

    @Test
    void registersOnlyTheActiveRoutesAndIsolatesTheirRequests() throws IOException, InterruptedException {
        var config = ConfigProvider.getConfig();
        assertThat(config.getConfigSources())
                .filteredOn(source -> source.getName().contains(ExampleExporters.SOURCE))
                .hasSize(standard ? 1 : 0);
        if (capture && hasLangChain4j && (standard || (additional > 0))) {
            assertCaptureDefaults();
        } else {
            assertNoCaptureSource();
        }
        assertThat(processors)
                .filteredOn(processor -> "io.quarkiverse.aitelemetry.core.otel.ConversationIdProcessor"
                        .equals(processor.getClass().getName()))
                .hasSize(propagation ? 1 : 0);
        assertThat(processors)
                .filteredOn(processor -> "io.quarkiverse.aitelemetry.core.otel.OtlpSpanProcessor"
                        .equals(processor.getClass().getName()))
                .hasSize(additional)
                .doesNotHaveDuplicates();

        var port = config.getValue(ExampleProvider.BASE_URL_KEY, URI.class)
                .getPort();
        var requests = new LinkedBlockingQueue<Request>();
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        server.createContext("/", exchange -> {
            try (exchange) {
                requests.add(new Request(exchange.getRequestURI().getPath(), exchange.getRequestHeaders().getFirst("X-Example"),
                        new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.ISO_8859_1)));
                exchange.sendResponseHeaders(200, -1);
            }
        });
        server.start();
        try {
            sendSpans();
            for (var processor : processors) {
                assertThat(processor.forceFlush()
                        .join(10, SECONDS)
                        .isSuccess())
                        .isTrue();
            }
            var expected = additional + (standard ? 1 : 0);
            var received = new ArrayList<Request>();
            for (var i = 0; i < expected; i++) {
                received.add(requests.poll(10, SECONDS));
            }
            assertThat(received)
                    .doesNotContainNull()
                    .extracting(Request::provider)
                    .doesNotHaveDuplicates();
            for (var request : received) {
                assertDelivery(request);
            }
            assertThat(requests)
                    .isEmpty();
        } finally {
            server.stop(0);
        }
    }

    private void sendSpans() {
        var parent = Baggage.builder()
                .put(ID.getKey(), "parent-id")
                .build()
                .storeInContext(Context.root());
        var span = tracer.spanBuilder("example-chat")
                .setParent(parent)
                .setAttribute("gen_ai.operation.name", "chat")
                .startSpan();
        assertThat(((ReadableSpan) span).getAttribute(ID))
                .isEqualTo(propagation ? "parent-id" : null);
        span.end();
        var explicit = tracer.spanBuilder("observation-east")
                .setParent(parent)
                .setAttribute(ID, "explicit-id")
                .startSpan();
        assertThat(((ReadableSpan) explicit).getAttribute(ID))
                .isEqualTo("explicit-id");
        explicit.end();
    }

    private void assertDelivery(Request request) {
        assertThat(request.body())
                .contains("example-chat");
        if (propagation) {
            assertThat(request.body())
                    .contains("parent-id");
        }
        switch (request.provider()) {
            case "east" -> {
                assertThat(additional)
                        .isPositive();
                assertThat(request.path())
                        .isEqualTo("/east");
                assertThat(request.body())
                        .contains("example.destination.east", "observation-east", "explicit-id")
                        .doesNotContain("example.destination.west");
            }
            case "west" -> {
                assertThat(additional)
                        .isEqualTo(2);
                assertThat(request.path())
                        .isEqualTo("/west");
                assertThat(request.body())
                        .contains("example.destination.west")
                        .doesNotContain("example.destination.east", "observation-east");
            }
            case "standard" -> {
                assertThat(standard)
                        .isTrue();
                assertThat(request.path())
                        .isEqualTo("/standard/v1/traces");
                assertThat(request.body())
                        .contains("observation-east", "explicit-id")
                        .doesNotContain("example.destination.");
            }
            default -> throw new AssertionError(request.provider());
        }
    }

    private record Request(String path, String provider, String body) {
    }
}
