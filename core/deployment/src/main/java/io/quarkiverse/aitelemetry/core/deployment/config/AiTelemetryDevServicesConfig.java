package io.quarkiverse.aitelemetry.core.deployment.config;

import io.quarkus.runtime.annotations.ConfigGroup;
import io.smallrye.config.WithDefault;

/**
 * Dev Services defaults for AI Telemetry providers.
 */
@ConfigGroup
public interface AiTelemetryDevServicesConfig {
    /**
     * Whether providers should discover or start Dev Services by default in dev and test modes.
     * Configuring a provider's connection skips discovery and startup for that provider.
     * Setting {@code quarkus.devservices.enabled=false} prevents startup even if a provider opts in.
     */
    @WithDefault("true")
    boolean enabled();

    /**
     * Whether providers should look for a matching service label on running containers in dev mode.
     * This setting leaves Compose discovery and reuse on live reload unchanged.
     */
    @WithDefault("true")
    boolean shared();
}
