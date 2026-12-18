package io.quarkiverse.aitelemetry.core.otel;

import io.opentelemetry.sdk.trace.SpanProcessor;
import io.opentelemetry.sdk.trace.export.BatchSpanProcessor;
import io.quarkus.arc.BeanCreator;
import io.quarkus.arc.SyntheticCreationalContext;
import io.quarkus.opentelemetry.runtime.config.runtime.OTelRuntimeConfig;
import io.quarkus.tls.TlsConfigurationRegistry;
import io.vertx.core.Vertx;

/**
 * Supplies the destination for one additional OTLP HTTP span exporter.
 * Provide a public subclass with a public no-argument constructor. Declare the provider's
 * synthetic injection points at build time and obtain their references in {@link #createDestination}.
 * Core owns the exporter, batching and processor lifecycle.
 */
public abstract class OtlpDestinationProvider implements BeanCreator<SpanProcessor> {
    /**
     * Creates the processor for the registered provider. When {@code quarkus.otel.sdk.disabled=true},
     * this returns a no-op without creating the destination or resolving transport dependencies.
     *
     * @param context the synthetic processor bean's creation context
     * @return the span processor for OpenTelemetry
     */
    @Override
    public final SpanProcessor create(SyntheticCreationalContext<SpanProcessor> context) {
        var runtimeConfig = context.getInjectedReference(OTelRuntimeConfig.class);
        if (runtimeConfig.sdkDisabled()) {
            return SpanProcessor.composite();
        }

        var providerName = (String) context.getParams()
                .get("providerName");
        var destination = createDestination(context);
        var exporter = OtlpSpanExportPipeline.create(providerName, destination,
                context.getInjectedReference(Vertx.class), context.getInjectedReference(TlsConfigurationRegistry.class));
        return new OtlpSpanProcessor(providerName, BatchSpanProcessor.create(exporter));
    }

    /**
     * Describes this provider's endpoint, headers, runtime settings and optional span contributors.
     * Core calls this method once per active processor, before creating its HTTP transport.
     *
     * @param context the creation context for looking up the provider's declared injection points
     * @return the destination for this processor
     */
    protected abstract OtlpDestination createDestination(SyntheticCreationalContext<SpanProcessor> context);
}
