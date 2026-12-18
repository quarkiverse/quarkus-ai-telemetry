package io.quarkiverse.aitelemetry.core.otel;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.net.ConnectException;
import java.net.URI;
import java.security.cert.CertPathBuilderException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import javax.net.ssl.SSLHandshakeException;

import org.jboss.logmanager.ExtLogRecord;
import org.jboss.logmanager.Level;
import org.jboss.logmanager.Logger;
import org.jboss.logmanager.formatters.PatternFormatter;
import org.jboss.logmanager.handlers.QueueHandler;
import org.junit.jupiter.api.AutoClose;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Isolated;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import io.opentelemetry.exporter.internal.FailedExportException;
import io.opentelemetry.sdk.common.CompletableResultCode;
import io.opentelemetry.sdk.common.export.HttpResponse;
import io.opentelemetry.sdk.trace.data.SpanData;
import io.opentelemetry.sdk.trace.export.SpanExporter;
import io.vertx.core.Vertx;

@Isolated
class FailureLoggingSpanExporterTests {
    private final SpanExporter delegate = mock(SpanExporter.class);
    private final List<SpanData> spans = List.of(mock(SpanData.class));
    private final OtlpDestination destination = OtlpDestinationTests.exampleDestinationBuilder()
            .baseUri(URI.create("https://user:url-secret@example.test:8443/tenant?key=base-secret"))
            .signalPath("v1/traces?token=signal-secret")
            .headers(Map.of("Authorization", "Basic header-secret"))
            .build();
    private final SpanExporter exporter = new FailureLoggingSpanExporter(delegate, "Example", destination);

    private final QueueHandler logs = new QueueHandler();
    @AutoClose
    final AutoCloseable logCapture = captureTransportDiagnostics();

    private AutoCloseable captureTransportDiagnostics() {
        var logger = Logger.getLogger("io.quarkiverse.aitelemetry.core.otel.transport");
        var previousLevel = logger.getLevel();
        logger.addHandler(logs);
        logger.setLevel(Level.DEBUG);
        return () -> {
            logger.removeHandler(logs);
            logger.setLevel(previousLevel);
            logs.close();
        };
    }

    @Test
    void passesThroughSuccessfulExportsSilently() {
        var success = CompletableResultCode.ofSuccess();
        when(delegate.export(spans))
                .thenReturn(success);

        assertThat(exporter.export(spans))
                .isSameAs(success);
        verify(delegate)
                .export(spans);
        assertThat(logs.getQueue())
                .isEmpty();
    }

    @Test
    void preservesAnAsynchronousExportFailureAndCountsSpansAtSubmission() {
        var batch = new ArrayList<>(List.of(mock(SpanData.class), mock(SpanData.class)));
        var pending = new CompletableResultCode();
        var failure = new ConnectException("Connection refused for proxy-user:proxy-secret");
        when(delegate.export(batch))
                .thenReturn(pending);

        var result = exporter.export(batch);
        assertThat(result)
                .isSameAs(pending)
                .returns(false, CompletableResultCode::isDone);
        assertThat(logs.getQueue())
                .isEmpty();

        batch.clear();
        pending.failExceptionally(failure);

        assertThat(result)
                .returns(true, CompletableResultCode::isDone)
                .returns(false, CompletableResultCode::isSuccess)
                .returns(failure, CompletableResultCode::getFailureThrowable);
        assertSingleWarning(2, "java.net.ConnectException");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = { "Bad Request", "Authorization: Basic header-secret" })
    void reportsOnlyTheHttpStatusCodeOnRejection(String statusMessage) {
        var response = mock(HttpResponse.class);
        when(response.getStatusCode())
                .thenReturn(400);
        when(response.getStatusMessage())
                .thenReturn(statusMessage);

        assertExportFailure(FailedExportException.httpFailedWithResponse(response), "server responded with HTTP 400");
    }

    @ParameterizedTest
    @ValueSource(ints = { 200, 503 })
    void reportsOnlyTheFinalOutcomeAfterVertxRetries(int finalStatus) throws Exception {
        var vertx = Vertx.vertx();
        try {
            var attempts = new AtomicInteger();
            var receiver = vertx.createHttpServer()
                    .requestHandler(request -> request.response()
                            .setStatusCode((attempts.incrementAndGet() == 1) ? 503 : finalStatus)
                            .end())
                    .listen(0, "127.0.0.1")
                    .toCompletionStage()
                    .toCompletableFuture()
                    .get(10, SECONDS);
            var local = destination.toBuilder()
                    .baseUri(URI.create("http://127.0.0.1:%d".formatted(receiver.actualPort())))
                    .build();

            var result = OtlpDestinationTests.exportSpanToLocalReceiver(vertx, local);

            assertThat(result)
                    .returns(true, CompletableResultCode::isDone)
                    .returns(finalStatus == 200, CompletableResultCode::isSuccess);
            assertThat(attempts.get())
                    .isGreaterThan(1);
            if (finalStatus == 200) {
                assertThat(logs.getQueue())
                        .isEmpty();
            } else {
                assertSingleWarning(1, local.safeLogTarget(), "server responded with HTTP 503");
            }
        } finally {
            vertx.close()
                    .toCompletionStage()
                    .toCompletableFuture()
                    .get(10, SECONDS);
        }
    }

    @Test
    void reportsTheNestedConnectionFailureWithoutItsMessage() {
        var cause = new ConnectException("Connection refused for proxy-user:proxy-secret");
        var failure = FailedExportException.httpFailedExceptionally(new IllegalStateException("key-secret", cause));

        assertExportFailure(failure, "java.net.ConnectException");
    }

    @Test
    void identifiesAnUntrustedCertificateWithoutLoggingTheException() {
        var handshake = new SSLHandshakeException("TLS handshake failed at https://user:url-secret@example.test");
        handshake.initCause(new CertPathBuilderException("certificate-secret"));
        handshake.addSuppressed(new IllegalArgumentException("suppressed-secret"));

        assertExportFailure(FailedExportException.httpFailedExceptionally(handshake),
                "unable to find valid certification path (java.security.cert.CertPathBuilderException)");
    }

    @Test
    void boundsTraversalOfCyclicCauses() {
        var failure = new IllegalStateException("key-secret");
        failure.initCause(new IllegalStateException("proxy-secret", failure));

        assertExportFailure(failure, "java.lang.IllegalStateException");
    }

    @Test
    void reportsFailureWithoutAThrowable() {
        var failure = CompletableResultCode.ofFailure();
        when(delegate.export(spans))
                .thenReturn(failure);

        assertThat(exporter.export(spans))
                .isSameAs(failure)
                .returns(null, CompletableResultCode::getFailureThrowable);
        assertSingleWarning(1, "no cause reported");
    }

    @Test
    void delegatesFlush() {
        var pending = new CompletableResultCode();
        when(delegate.flush())
                .thenReturn(pending);

        assertThat(exporter.flush())
                .isSameAs(pending);
        verify(delegate)
                .flush();
    }

    @Test
    void delegatesShutdown() {
        var pending = new CompletableResultCode();
        when(delegate.shutdown())
                .thenReturn(pending);

        assertThat(exporter.shutdown())
                .isSameAs(pending);
        verify(delegate)
                .shutdown();
    }

    @Test
    void delegatesClose() {
        exporter.close();

        verify(delegate)
                .close();
    }

    private void assertExportFailure(Throwable failure, String reason) {
        var result = CompletableResultCode.ofExceptionalFailure(failure);
        when(delegate.export(spans))
                .thenReturn(result);

        assertThat(exporter.export(spans))
                .isSameAs(result)
                .returns(false, CompletableResultCode::isSuccess)
                .returns(failure, CompletableResultCode::getFailureThrowable);
        assertSingleWarning(1, reason);
    }

    private void assertSingleWarning(int spanCount, String reason) {
        assertSingleWarning(spanCount, "https://example.test:8443/tenant/v1/traces", reason);
    }

    private void assertSingleWarning(int spanCount, String target, String reason) {
        assertThat(logs.getQueue())
                .singleElement()
                .returns(null, ExtLogRecord::getThrown)
                .extracting(new PatternFormatter("%p %s")::format)
                .isEqualTo("WARN Failed to export %d span(s) to Example at %s: %s".formatted(spanCount, target, reason));
    }
}
