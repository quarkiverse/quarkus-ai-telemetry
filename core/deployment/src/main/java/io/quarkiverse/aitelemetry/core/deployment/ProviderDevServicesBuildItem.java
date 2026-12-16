package io.quarkiverse.aitelemetry.core.deployment;

import java.util.Objects;
import java.util.function.Supplier;

import io.quarkiverse.aitelemetry.core.deployment.config.ProviderDevServicesConfig;
import io.quarkus.builder.item.MultiBuildItem;
import io.quarkus.deployment.builditem.DevServicesResultBuildItem;

/**
 * Registers a provider's Dev Services with AI Telemetry during augmentation.
 * Produce one item per provider. Core registers the feature in dev and test modes when Quarkus
 * enables Dev Services. It invokes discovery only when the provider is enabled, the application
 * has no connection configured and the container runtime is available.
 */
public final class ProviderDevServicesBuildItem extends MultiBuildItem {
    private final String feature;
    private final ProviderDevServicesConfig config;
    private final String connectionProperty;
    private final Supplier<DevServicesResultBuildItem> discovery;

    private ProviderDevServicesBuildItem(Builder builder) {
        feature = Objects.requireNonNull(builder.feature, "feature");
        config = Objects.requireNonNull(builder.config, "config");
        connectionProperty = Objects.requireNonNull(builder.connectionProperty, "connectionProperty");
        discovery = Objects.requireNonNull(builder.discovery, "discovery");
    }

    /**
     * @return a builder for a provider registration
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * @return a builder initialized with this registration
     */
    public Builder toBuilder() {
        return new Builder(this);
    }

    String feature() {
        return feature;
    }

    ProviderDevServicesConfig config() {
        return config;
    }

    String connectionProperty() {
        return connectionProperty;
    }

    DevServicesResultBuildItem discover() {
        return discovery.get();
    }

    /**
     * Builds an immutable provider registration. All four settings are required.
     */
    public static final class Builder {
        private String feature;
        private ProviderDevServicesConfig config;
        private String connectionProperty;
        private Supplier<DevServicesResultBuildItem> discovery;

        private Builder() {
        }

        private Builder(ProviderDevServicesBuildItem provider) {
            feature = provider.feature;
            config = provider.config;
            connectionProperty = provider.connectionProperty;
            discovery = provider.discovery;
        }

        /**
         * @param feature the unique feature name used by the provider's Dev Services result
         * @return this builder
         */
        public Builder feature(String feature) {
            this.feature = feature;
            return this;
        }

        /**
         * @param config the provider's build-time Dev Services group
         * @return this builder
         */
        public Builder config(ProviderDevServicesConfig config) {
            this.config = config;
            return this;
        }

        /**
         * @param connectionProperty the full property name that selects an external connection
         * @return this builder
         */
        public Builder connectionProperty(String connectionProperty) {
            this.connectionProperty = connectionProperty;
            return this;
        }

        /**
         * @param discovery a callback that returns a discovered service or a lazy owned service
         *        for Quarkus to start. Keep container configuration and locator calls inside the callback.
         * @return this builder
         */
        public Builder discovery(Supplier<DevServicesResultBuildItem> discovery) {
            this.discovery = discovery;
            return this;
        }

        /**
         * @return the registration without invoking discovery
         */
        public ProviderDevServicesBuildItem build() {
            return new ProviderDevServicesBuildItem(this);
        }
    }
}
