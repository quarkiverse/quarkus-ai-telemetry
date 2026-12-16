package io.quarkiverse.aitelemetry.core.deployment;

import java.util.function.BooleanSupplier;

import io.quarkiverse.aitelemetry.core.deployment.config.ProviderDevServicesConfig;
import io.quarkus.runtime.configuration.ConfigUtils;

/**
 * Determines whether a provider should attempt Dev Services discovery during augmentation.
 * Core applies the launch mode and Quarkus Dev Services gates before evaluating each
 * {@link ProviderDevServicesBuildItem}.
 */
public enum DevServicesActivation {
    /** The provider's effective Dev Services setting disables startup. */
    DISABLED,
    /** The application supplies the provider's connection. */
    EXTERNAL_CONNECTION,
    /** The provider needs a service but cannot access the container runtime. */
    RUNTIME_UNAVAILABLE,
    /** The provider can look for an existing service before starting its own. */
    START_DISCOVERY;

    /**
     * Checks provider enablement, connection configuration and container runtime availability in order.
     * Each check runs only if the preceding checks allow discovery.
     * <p>
     * {@link ConfigUtils#isPropertyPresent(String)} checks the active profile without expanding expressions.
     * A nonempty value, including an unresolved expression, counts as a connection. An absent or empty value
     * permits the runtime check.
     * <p>
     * Quarkus supplies an owned service's generated connection at runtime, outside the next augmentation's
     * configuration. An application setting still counts even if it matches the previous service's URL.
     *
     * @param provider the provider's effective build-time settings
     * @param connectionProperty the name of the provider's connection property
     * @param runtimeAvailable a lazy runtime check such as {@code dockerStatus::isContainerRuntimeAvailable}
     * @return the first reason to skip discovery, or {@link #START_DISCOVERY}
     */
    public static DevServicesActivation evaluate(ProviderDevServicesConfig provider, String connectionProperty,
            BooleanSupplier runtimeAvailable) {
        return evaluate(provider, () -> ConfigUtils.isPropertyPresent(connectionProperty), runtimeAvailable);
    }

    static DevServicesActivation evaluate(ProviderDevServicesConfig provider, BooleanSupplier hasExternalConnection,
            BooleanSupplier runtimeAvailable) {
        if (!provider.enabled()) {
            return DISABLED;
        } else if (hasExternalConnection.getAsBoolean()) {
            return EXTERNAL_CONNECTION;
        } else if (!runtimeAvailable.getAsBoolean()) {
            return RUNTIME_UNAVAILABLE;
        } else {
            return START_DISCOVERY;
        }
    }
}
