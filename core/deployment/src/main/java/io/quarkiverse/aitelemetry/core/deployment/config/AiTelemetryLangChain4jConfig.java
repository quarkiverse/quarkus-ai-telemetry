package io.quarkiverse.aitelemetry.core.deployment.config;

import io.quarkus.runtime.annotations.ConfigGroup;
import io.smallrye.config.WithDefault;

/**
 * Application-wide settings for AI Telemetry integration with Quarkus LangChain4j.
 */
@ConfigGroup
public interface AiTelemetryLangChain4jConfig {
    /**
     * Tracing settings shared by all providers.
     */
    TracingConfig tracing();

    /**
     * Controls how AI Telemetry supplies Quarkus LangChain4j tracing defaults.
     */
    @ConfigGroup
    interface TracingConfig {
        /**
         * Whether AI Telemetry should supply defaults for capturing prompts, completions,
         * tool arguments and tool results when Quarkus LangChain4j is present and tracing
         * is enabled. Explicit Quarkus LangChain4j capture settings take precedence.
         */
        @WithDefault("true")
        boolean defaultsEnabled();
    }
}
