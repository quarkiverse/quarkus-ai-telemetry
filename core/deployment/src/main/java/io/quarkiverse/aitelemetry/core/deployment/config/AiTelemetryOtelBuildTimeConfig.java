package io.quarkiverse.aitelemetry.core.deployment.config;

import io.quarkiverse.aitelemetry.core.config.ExportTarget;
import io.quarkus.runtime.annotations.ConfigGroup;
import io.smallrye.config.WithDefault;

/**
 * OpenTelemetry tracing defaults for AI Telemetry providers.
 */
@ConfigGroup
public interface AiTelemetryOtelBuildTimeConfig {
    /**
     * Whether providers should enable trace export by default. Inherits {@code quarkus.otel.enabled}
     * and falls back to {@code true} when that property is absent.
     * Providers still require the OpenTelemetry extension. Setting either {@code quarkus.otel.enabled}
     * or {@code quarkus.otel.traces.enabled} to {@code false} prevents tracing.
     */
    @WithDefault("${quarkus.otel.enabled:true}")
    boolean enabled();

    /**
     * Which exporter participating providers use unless they override this setting.
     * {@code ADDITIONAL_EXPORTER} adds a dedicated exporter for each provider.
     * {@code DEFAULT_EXPORTER} configures the built-in Quarkus OTLP exporter for a single active provider.
     */
    @WithDefault("ADDITIONAL_EXPORTER")
    ExportTarget exportTarget();

    /**
     * Copy {@code gen_ai.conversation.id} from parent baggage when a span starts without an explicit ID.
     * Applies to both export targets when any provider exports traces. All exporters can see the copied ID.
     */
    @WithDefault("true")
    boolean propagateConversationId();
}
