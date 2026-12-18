package io.quarkiverse.aitelemetry.langfuse.config;

import io.quarkiverse.aitelemetry.core.config.ProviderOtelConfig;
import io.quarkus.runtime.annotations.ConfigGroup;
import io.smallrye.config.WithDefault;

/**
 * Runtime exporter settings under {@code quarkus.ai-telemetry.langfuse.otel}.
 */
@ConfigGroup
public interface LangfuseOtelConfig extends ProviderOtelConfig {
    /**
     * The path used for ingesting traces in the OpenTelemetry integration
     * for Langfuse, relative to the base URL.
     */
    @WithDefault("api/public/otel/v1/traces")
    String traceIngestionPath();

    /**
     * The full trace URL exposed to callers. The additional exporter uses the base URL
     * and trace ingestion path directly. Overriding this URL does not redirect exports.
     */
    @WithDefault("${quarkus.ai-telemetry.langfuse.base-url}/${quarkus.ai-telemetry.langfuse.otel.trace-ingestion-path}")
    String traceIngestionUrl();
}
