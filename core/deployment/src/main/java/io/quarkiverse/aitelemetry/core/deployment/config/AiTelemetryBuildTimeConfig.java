package io.quarkiverse.aitelemetry.core.deployment.config;

import static io.quarkus.runtime.annotations.ConfigPhase.BUILD_TIME;

import io.quarkus.runtime.annotations.ConfigRoot;
import io.smallrye.config.ConfigMapping;

/**
 * Build-time defaults for AI Telemetry providers. These settings do not affect how core
 * detects OpenTelemetry or Quarkus LangChain4j.
 */
@ConfigRoot(phase = BUILD_TIME)
@ConfigMapping(prefix = "quarkus.ai-telemetry")
public interface AiTelemetryBuildTimeConfig {
    /**
     * Dev Services defaults that providers can inherit.
     */
    AiTelemetryDevServicesConfig devservices();

    /**
     * OpenTelemetry defaults that providers can inherit.
     */
    AiTelemetryOtelBuildTimeConfig otel();

    /**
     * Application-wide settings for Quarkus LangChain4j integration.
     */
    AiTelemetryLangChain4jConfig langchain4j();
}
