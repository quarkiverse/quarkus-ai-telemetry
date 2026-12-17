package io.quarkiverse.aitelemetry.core.deployment.config;

import io.quarkus.runtime.annotations.ConfigGroup;
import io.smallrye.config.WithDefault;

/**
 * Build-time Dev Services settings for an AI Telemetry provider.
 * Extend this group under the provider's {@code devservices} property and override
 * {@link #serviceName()} with a provider-specific {@link WithDefault}.
 * Enablement and sharing inherit independently from {@link AiTelemetryDevServicesConfig}.
 */
@ConfigGroup
public interface ProviderDevServicesConfig {
    /**
     * Whether the provider should discover or start a service in dev and test modes
     * when the application has no connection configured.
     * Inherits {@code quarkus.ai-telemetry.devservices.enabled} unless explicitly configured.
     * Setting {@code quarkus.devservices.enabled=false} prevents startup even if the provider opts in.
     */
    @WithDefault("${quarkus.ai-telemetry.devservices.enabled}")
    boolean enabled();

    /**
     * Whether the provider should look for a container labeled with the service name in dev mode.
     * Inherits {@code quarkus.ai-telemetry.devservices.shared} unless explicitly configured.
     * Disabling lookup only affects this application. Quarkus may still label a new container,
     * discover a Compose service or reuse an unchanged service on live reload.
     */
    @WithDefault("${quarkus.ai-telemetry.devservices.shared}")
    boolean shared();

    /**
     * The label value used to find a shared container in dev mode.
     * Each provider supplies its own default.
     */
    String serviceName();
}
