package io.quarkiverse.aitelemetry.core.deployment.config;

import io.quarkus.runtime.annotations.ConfigGroup;
import io.smallrye.config.WithDefault;

/**
 * Dev Services defaults for AI Telemetry providers.
 */
@ConfigGroup
public interface AiTelemetryDevServicesConfig {
    /**
     * Whether providers should start Dev Services by default in dev and test modes.
     * Setting {@code quarkus.devservices.enabled=false} prevents startup even if a provider opts in.
     */
    @WithDefault("true")
    boolean enabled();

    /**
     * Whether providers should look for a matching Dev Services container to share
     * in dev mode before starting a new one.
     */
    @WithDefault("true")
    boolean shared();
}
