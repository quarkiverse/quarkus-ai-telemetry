package io.quarkiverse.aitelemetry.core.otel;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.concurrent.LinkedBlockingQueue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import io.opentelemetry.sdk.common.CompletableResultCode;
import io.opentelemetry.sdk.trace.ReadWriteSpan;
import io.opentelemetry.sdk.trace.SdkTracerProvider;
import io.opentelemetry.sdk.trace.data.SpanData;
import io.opentelemetry.sdk.trace.export.SimpleSpanProcessor;
import io.opentelemetry.sdk.trace.export.SpanExporter;
import io.quarkiverse.aitelemetry.core.config.OtlpProxyOptionsConfig;
import io.quarkiverse.aitelemetry.core.config.ProviderOtelConfig;
import io.quarkiverse.aitelemetry.core.config.SpanFilterType;
import io.quarkus.tls.TlsConfigurationRegistry;
import io.vertx.core.Vertx;

class OtlpDestinationTests {
    private static final String SIGNAL = "api/otel/v1/traces";

    static OtlpDestination.Builder exampleDestinationBuilder() {
        var config = mock(ProviderOtelConfig.class);
        when(config.spanFilter()).thenReturn(SpanFilterType.AI_ONLY);
        when(config.proxyOptions()).thenReturn(mock(OtlpProxyOptionsConfig.class));
        return OtlpDestination.builder()
                .baseUri(URI.create("https://example.test/deployment/"))
                .signalPath(SIGNAL)
                .config(config);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = { "relative", "//example.test/path", "https:/missing-host", "ftp://user:secret@example.test" })
    void rejectsInvalidBaseUrisWithoutRevealingValues(URI baseUri) {
        var builder = exampleDestinationBuilder()
                .baseUri(baseUri);

        assertThatThrownBy(builder::build)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("baseUri")
                .hasMessageNotContaining("secret");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "  ")
    void requiresANonblankSignalPath(String signalPath) {
        var builder = exampleDestinationBuilder()
                .signalPath(signalPath);

        assertThatThrownBy(builder::build)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("signalPath");
    }

    @Test
    void requiresProviderConfiguration() {
        var builder = OtlpDestination.builder()
                .baseUri(URI.create("https://example.test"))
                .signalPath(SIGNAL);

        assertThatThrownBy(builder::build)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("config");
    }

    @Test
    void isolatesDestinationHeadersFromLaterChanges() {
        var headers = new HashMap<>(Map.of("Authorization", "test-token"));
        var destination = exampleDestinationBuilder()
                .headers(headers)
                .build();
        headers.clear();

        assertThat(destination.headers())
                .containsExactlyEntriesOf(Map.of("Authorization", "test-token"));
        assertThat(destination.toString())
                .doesNotContain("test-token");
        assertThatThrownBy(() -> destination.headers().clear())
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void replacesHeadersOnACopyWithoutChangingTheOriginal() {
        var original = exampleDestinationBuilder()
                .headers(Map.of("Authorization", "original"))
                .build();
        var copy = original.toBuilder()
                .headers(Map.of("X-Token", "replacement"))
                .build();

        assertThat(original.headers())
                .containsExactlyEntriesOf(Map.of("Authorization", "original"));
        assertThat(copy.headers())
                .containsExactlyEntriesOf(Map.of("X-Token", "replacement"));
    }

    @Test
    void snapshotsResolvedSettingsAtBuildTimeAndReplacesThemOnlyOnTheCopy() {
        var config = mock(ProviderOtelConfig.class);
        var proxy = mock(OtlpProxyOptionsConfig.class);
        when(config.proxyOptions()).thenReturn(proxy);
        var builder = exampleDestinationBuilder()
                .config(config);
        when(config.spanFilter()).thenReturn(SpanFilterType.ALL);
        when(config.tlsConfigurationName()).thenReturn(Optional.of("first"));
        when(proxy.enabled()).thenReturn(true);
        when(proxy.host()).thenReturn(Optional.of("proxy.test"));
        when(proxy.port()).thenReturn(OptionalInt.of(8080));
        when(proxy.username()).thenReturn(Optional.of("proxy-user"));
        when(proxy.password()).thenReturn(Optional.of("proxy-secret"));
        var original = builder.build();

        when(config.spanFilter()).thenReturn(SpanFilterType.AI_ONLY);
        when(config.tlsConfigurationName()).thenReturn(Optional.of("second"));
        when(proxy.enabled()).thenReturn(false);
        when(proxy.host()).thenReturn(Optional.empty());
        when(proxy.port()).thenReturn(OptionalInt.empty());
        when(proxy.username()).thenReturn(Optional.empty());
        when(proxy.password()).thenReturn(Optional.empty());
        var copy = original.toBuilder()
                .build();
        var replacement = copy.toBuilder()
                .config(config)
                .build();

        assertThat(copy)
                .isEqualTo(original)
                .isNotSameAs(original);
        assertThat(original.config())
                .isNotSameAs(config)
                .returns(SpanFilterType.ALL, ProviderOtelConfig::spanFilter)
                .returns(Optional.of("first"), ProviderOtelConfig::tlsConfigurationName);
        assertThat(original.config().proxyOptions())
                .isNotSameAs(proxy)
                .returns(true, OtlpProxyOptionsConfig::enabled)
                .returns(Optional.of("proxy.test"), OtlpProxyOptionsConfig::host)
                .returns(OptionalInt.of(8080), OtlpProxyOptionsConfig::port)
                .returns(Optional.of("proxy-user"), OtlpProxyOptionsConfig::username)
                .returns(Optional.of("proxy-secret"), OtlpProxyOptionsConfig::password);
        assertThat(replacement.config())
                .returns(SpanFilterType.AI_ONLY, ProviderOtelConfig::spanFilter)
                .returns(Optional.of("second"), ProviderOtelConfig::tlsConfigurationName);
        assertThat(replacement.config().proxyOptions())
                .returns(false, OtlpProxyOptionsConfig::enabled)
                .returns(Optional.empty(), OtlpProxyOptionsConfig::username)
                .returns(Optional.empty(), OtlpProxyOptionsConfig::password);
        assertThat(List.of(copy, copy.config(), copy.config().proxyOptions()))
                .allSatisfy(value -> assertThat(value.toString())
                        .doesNotContain("proxy-user", "proxy-secret"));
    }

    @Test
    void preservesRawUriComponentsAndOmitsCredentialsAndQueriesFromDiagnostics() {
        var destination = exampleDestinationBuilder()
                .baseUri(URI.create("https://user:secret@[::1]:8443/a%20b///?key=base-secret/#private"))
                .signalPath("//v1/traces?key=signal-secret#private")
                .headers(Map.of("Authorization", "header-secret"))
                .build();
        var copy = destination.toBuilder()
                .build();

        assertThat(copy)
                .isEqualTo(destination)
                .returns(URI.create("https://user:secret@[::1]:8443/a%20b?key=base-secret/#private"), OtlpDestination::baseUri)
                .returns("/v1/traces?key=signal-secret#private", OtlpDestination::signalPath)
                .returns("https://[::1]:8443/a%20b/v1/traces", OtlpDestination::safeLogTarget);
        assertThat(copy.toString())
                .contains(copy.safeLogTarget())
                .doesNotContain("secret", "Authorization", "user", "private");
    }

    @Test
    void omitsMultilineQueryValuesFromDiagnostics() {
        var destination = exampleDestinationBuilder()
                .signalPath("v1/traces?token=secret\r\nmore-secret")
                .build();

        assertThat(destination.safeLogTarget())
                .isEqualTo("https://example.test/deployment/v1/traces");
        assertThat(destination.toString())
                .doesNotContain("secret", "\r", "\n");
    }

    @Test
    void postsUncompressedProtobufToTheDeploymentPathWithOneSeparator() throws Exception {
        var vertx = Vertx.vertx();
        try {
            var requests = new LinkedBlockingQueue<ReceivedRequest>();
            var receiver = vertx.createHttpServer()
                    .requestHandler(request -> request.body()
                            .onSuccess(body -> {
                                requests.add(new ReceivedRequest(request.method().name(), request.uri(),
                                        request.getHeader("Content-Type"), request.getHeader("Content-Encoding"),
                                        request.getHeader("X-Example"), body.toString(StandardCharsets.ISO_8859_1)));
                                request.response()
                                        .end();
                            }))
                    .listen(0, "127.0.0.1")
                    .toCompletionStage()
                    .toCompletableFuture()
                    .get(10, SECONDS);
            var origin = "http://127.0.0.1:%d".formatted(receiver.actualPort());
            for (var prefix : List.of("", "/", "/tenant", "/tenant/", "/tenant///")) {
                for (var separator : List.of("", "/", "//")) {
                    var destination = exampleDestinationBuilder()
                            .baseUri(URI.create(origin.concat(prefix)))
                            .signalPath(separator.concat(SIGNAL))
                            .headers(Map.of("X-Example", "test-header"))
                            .build();
                    var expectedPath = prefix.contains("tenant") ? "/tenant/".concat(SIGNAL) : "/".concat(SIGNAL);

                    assertThat(exportSpanToLocalReceiver(vertx, destination))
                            .returns(true, CompletableResultCode::isSuccess);

                    assertThat(requests.poll(10, SECONDS))
                            .isNotNull()
                            .returns("POST", ReceivedRequest::method)
                            .returns(expectedPath, ReceivedRequest::uri)
                            .returns("application/x-protobuf", ReceivedRequest::contentType)
                            .returns(null, ReceivedRequest::contentEncoding)
                            .returns("test-header", ReceivedRequest::exampleHeader)
                            .extracting(ReceivedRequest::body)
                            .asString()
                            .contains("example-operation");
                    assertThat(destination.safeLogTarget())
                            .isEqualTo(origin.concat(expectedPath));
                }
            }
        } finally {
            vertx.close()
                    .toCompletionStage()
                    .toCompletableFuture()
                    .get(10, SECONDS);
        }
    }

    static CompletableResultCode exportSpanToLocalReceiver(Vertx vertx, OtlpDestination destination) {
        try (var exporter = OtlpHttpSpanExporterFactory.create("Example", destination, vertx,
                mock(TlsConfigurationRegistry.class))) {
            return exporter.export(List.of(endedExampleSpan()))
                    .join(10, SECONDS);
        }
    }

    private static SpanData endedExampleSpan() {
        // The SDK returns a no-op tracer without a processor. Export the ended span explicitly in the test.
        try (var provider = SdkTracerProvider.builder()
                .addSpanProcessor(SimpleSpanProcessor.create(SpanExporter.composite()))
                .build()) {
            var span = (ReadWriteSpan) provider.get("example")
                    .spanBuilder("example-operation")
                    .setNoParent()
                    .startSpan();
            span.end();
            return span.toSpanData();
        }
    }

    private record ReceivedRequest(String method, String uri, String contentType, String contentEncoding, String exampleHeader,
            String body) {
    }
}
