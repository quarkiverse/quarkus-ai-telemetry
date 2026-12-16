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
         * Whether core should enable capture by default when at least one provider requests it,
         * Quarkus LangChain4j is present and OpenTelemetry tracing is enabled.
         * Prompts, completions, tool arguments and tool results may be visible to every exporter
         * receiving those spans.
         * <p>
         * This switch applies to all providers. Disabling it leaves trace export and explicit
         * Quarkus LangChain4j capture settings unchanged. Each explicit setting overrides its default.
         */
        @WithDefault("true")
        boolean defaultsEnabled();
    }
}
