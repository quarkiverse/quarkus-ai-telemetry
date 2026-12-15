package io.quarkiverse.aitelemetry.core.deployment.config;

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
}
