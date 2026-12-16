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
     * Whether to configure trace export to Langfuse. Inherits {@code quarkus.ai-telemetry.otel.enabled}
     * unless explicitly set to {@code true} or {@code false} for Langfuse.
     * <p>
     * Both export targets require {@code quarkus-opentelemetry} and tracing enabled at build time.
     * Setting either {@code quarkus.otel.enabled} or {@code quarkus.otel.traces.enabled} to {@code false}
     * prevents trace export even when Langfuse explicitly opts in.
     * <p>
     * Both targets request application-wide capture defaults from AI Telemetry when export is enabled.
     * Core supplies them when Quarkus LangChain4j is available and
     * {@code quarkus.ai-telemetry.langchain4j.tracing.defaults-enabled} is true.
     * Disabling Langfuse export leaves requests from other providers in effect.
     */
    @WithDefault("${quarkus.ai-telemetry.otel.enabled}")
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
