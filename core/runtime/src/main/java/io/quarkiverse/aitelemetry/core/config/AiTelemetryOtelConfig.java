package io.quarkiverse.aitelemetry.core.config;

import io.quarkus.runtime.annotations.ConfigGroup;
import io.smallrye.config.WithDefault;

/**
 * Runtime OpenTelemetry defaults for AI Telemetry providers.
 */
@ConfigGroup
public interface AiTelemetryOtelConfig {
    /**
     * Which spans providers should export by default. {@code AI_ONLY} includes spans that
     * represent AI operations and their ancestors. {@code ALL} includes every span.
     */
    @WithDefault("AI_ONLY")
    SpanFilterType spanFilter();
}
