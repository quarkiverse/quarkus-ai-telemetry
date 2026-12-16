package io.quarkiverse.aitelemetry.langfuse.deployment.config;

import io.quarkus.runtime.annotations.ConfigGroup;
import io.smallrye.config.WithDefault;

/**
 * Build-time configuration group for automatic OpenTelemetry integration,
 * mapped to properties under {@code quarkus.ai-telemetry.langfuse.otel}.
 */
@ConfigGroup
public interface LangfuseOtelBuildTimeConfig {
    /**
     * Whether to configure trace export to Langfuse when {@code quarkus-opentelemetry}
     * is installed and tracing is enabled at build time. If Quarkus LangChain4j is also
     * available, enabling this integration supplies defaults for capturing prompts,
     * completions, tool arguments and tool results.
     * <p>
     * Defaults to the value of {@code quarkus.otel.enabled}, falling back to {@code true}
     * if that property is not set.
     */
    @WithDefault("${quarkus.otel.enabled:true}")
    boolean enabled();

    /**
     * Selects how to send traces to Langfuse. {@code ALL} adds a dedicated Langfuse exporter alongside
     * the configured exporters. Only the dedicated exporter enriches spans and applies {@code span-filter}.
     * {@code LANGFUSE_ONLY} sends spans directly to Langfuse through the standard Quarkus OTLP exporter.
     *
     * @return the export target, defaulting to {@link ExportTarget#ALL}
     */
    @WithDefault("ALL")
    ExportTarget exportTarget();

    /**
     * Export routes for Langfuse traces.
     */
    enum ExportTarget {
        /**
         * Adds the dedicated Langfuse span processor alongside existing exporters.
         */
        ALL,

        /**
         * Configures the standard Quarkus OTLP exporter for Langfuse without the dedicated processor.
         */
        LANGFUSE_ONLY;
    }
}
