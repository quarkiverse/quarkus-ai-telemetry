package io.quarkiverse.aitelemetry.core.config;

import static io.quarkus.runtime.annotations.ConfigPhase.RUN_TIME;

import io.quarkus.runtime.annotations.ConfigRoot;
import io.smallrye.config.ConfigMapping;

/**
 * Runtime defaults for AI Telemetry providers.
 */
@ConfigRoot(phase = RUN_TIME)
@ConfigMapping(prefix = "quarkus.ai-telemetry")
public interface AiTelemetryConfig {
    /**
     * OpenTelemetry defaults that providers can inherit.
     */
    AiTelemetryOtelConfig otel();
}
