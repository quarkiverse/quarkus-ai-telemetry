package io.quarkiverse.aitelemetry.core.otel;

import java.time.Duration;

import org.eclipse.microprofile.config.Config;
import org.eclipse.microprofile.config.ConfigProvider;

import io.opentelemetry.api.metrics.MeterProvider;
import io.opentelemetry.exporter.otlp.internal.HttpExporter;
import io.opentelemetry.exporter.otlp.internal.HttpExporterBuilder;
import io.opentelemetry.sdk.common.InternalTelemetryVersion;
import io.opentelemetry.sdk.common.export.MemoryMode;
import io.opentelemetry.sdk.common.internal.ComponentId;
import io.opentelemetry.sdk.common.internal.StandardComponentId;
import io.opentelemetry.sdk.trace.export.SpanExporter;
import io.quarkus.opentelemetry.runtime.exporter.otlp.sender.VertxHttpSender;
import io.quarkus.opentelemetry.runtime.exporter.otlp.tracing.VertxHttpSpanExporter;
import io.quarkus.tls.TlsConfigurationRegistry;
import io.vertx.core.Vertx;

final class OtlpHttpSpanExporterFactory {
    private static final Duration EXPORT_TIMEOUT = Duration.ofSeconds(10);

    private OtlpHttpSpanExporterFactory() {
    }

    static SpanExporter create(String providerName, OtlpDestination destination, Vertx vertx,
            TlsConfigurationRegistry registry) {
        var memoryMode = resolveMemoryMode(ConfigProvider.getConfig());
        var customizer = new OtlpHttpClientOptionsCustomizer(providerName, destination, registry);
        var sender = new VertxHttpSender(
                destination.baseUri(),
                destination.signalPath(),
                false,
                EXPORT_TIMEOUT,
                destination.headers(),
                "application/x-protobuf",
                customizer,
                vertx);
        var httpExporter = new HttpExporter(
                ComponentId.generateLazy(StandardComponentId.ExporterType.OTLP_HTTP_SPAN_EXPORTER),
                sender,
                MeterProvider::noop,
                InternalTelemetryVersion.LATEST,
                destination.baseUri(),
                false,
                HttpExporterBuilder.DEFAULT_MAX_REQUEST_BODY_SIZE);

        return new FailureLoggingSpanExporter(new VertxHttpSpanExporter(httpExporter, memoryMode), providerName, destination);
    }

    static MemoryMode resolveMemoryMode(Config config) {
        return config.getOptionalValue("quarkus.otel.exporter.otlp.memory-mode", MemoryMode.class)
                .orElse(MemoryMode.IMMUTABLE_DATA);
    }
}
