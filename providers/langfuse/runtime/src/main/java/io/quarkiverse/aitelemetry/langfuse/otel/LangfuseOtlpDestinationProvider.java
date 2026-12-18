package io.quarkiverse.aitelemetry.langfuse.otel;

import java.net.URI;
import java.util.Map;

import io.opentelemetry.sdk.trace.SpanProcessor;
import io.quarkiverse.aitelemetry.core.otel.OtlpDestination;
import io.quarkiverse.aitelemetry.core.otel.OtlpDestinationProvider;
import io.quarkiverse.aitelemetry.langfuse.config.LangfuseConfig;
import io.quarkus.arc.SyntheticCreationalContext;

/**
 * Supplies the additional Langfuse OTLP HTTP destination and its span contributor.
 */
public final class LangfuseOtlpDestinationProvider extends OtlpDestinationProvider {
    @Override
    protected OtlpDestination createDestination(SyntheticCreationalContext<SpanProcessor> context) {
        var config = context.getInjectedReference(LangfuseConfig.class);
        var otel = config.otel();

        return OtlpDestination.builder()
                .baseUri(URI.create(config.baseUrl()))
                .signalPath(otel.traceIngestionPath())
                .config(otel)
                .headers(Map.of("Authorization", LangfuseAuthorization.basic(config.publicKey(), config.secretKey()),
                        "x-langfuse-ingestion-version", "4"))
                .addSpanContributor(new LangfuseSpanContributor(config.environment()))
                .build();
    }
}
