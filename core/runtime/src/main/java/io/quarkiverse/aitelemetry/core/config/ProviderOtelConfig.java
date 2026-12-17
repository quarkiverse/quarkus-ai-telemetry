package io.quarkiverse.aitelemetry.core.config;

import java.util.Optional;

import io.quarkus.runtime.annotations.ConfigGroup;
import io.smallrye.config.WithDefault;

/**
 * Runtime settings for a provider's additional OTLP exporter.
 * Extend this group under the provider's {@code otel} property to inherit the global span
 * filter and configure TLS and proxy settings independently for each provider.
 * The default Quarkus exporter uses its own transport settings.
 */
@ConfigGroup
public interface ProviderOtelConfig {
    /**
     * Selects spans after enrichment when {@code export-target=ADDITIONAL_EXPORTER}.
     * Inherits {@code quarkus.ai-telemetry.otel.span-filter} unless explicitly configured.
     * {@code AI_ONLY} keeps GenAI spans, additional provider matches and their same-trace ancestors
     * in the batch. A conversation ID alone does not qualify a span. {@code ALL} keeps every span.
     * The default Quarkus exporter ignores this setting.
     */
    @WithDefault("${quarkus.ai-telemetry.otel.span-filter}")
    SpanFilterType spanFilter();

    /**
     * TLS registry configuration name for HTTPS. Inherits
     * {@code quarkus.otel.exporter.otlp.traces.tls-configuration-name} when unset.
     * If neither name is set, the exporter uses the default TLS configuration.
     * A missing named configuration fails startup for HTTPS. HTTP skips the registry lookup.
     */
    @WithDefault("${quarkus.otel.exporter.otlp.traces.tls-configuration-name:}")
    Optional<String> tlsConfigurationName();

    /**
     * Proxy settings for this provider's additional exporter. The Quarkus proxy registry is not used.
     */
    OtlpProxyOptionsConfig proxyOptions();
}
