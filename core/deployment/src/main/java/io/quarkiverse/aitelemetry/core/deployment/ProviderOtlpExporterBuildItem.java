package io.quarkiverse.aitelemetry.core.deployment;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.jboss.jandex.DotName;

import io.quarkiverse.aitelemetry.core.otel.DefaultOtlpConfigBuilder;
import io.quarkiverse.aitelemetry.core.otel.OtlpDestinationProvider;
import io.quarkus.builder.item.MultiBuildItem;

/**
 * Describes one provider's OTLP export target during augmentation. Supply only registration
 * metadata here. Resolve connection settings and credentials at runtime.
 */
public final class ProviderOtlpExporterBuildItem extends MultiBuildItem {
    private final String providerName;
    private final boolean enabled;
    private final boolean capture;
    private final Route route;

    private ProviderOtlpExporterBuildItem(String providerName, Boolean enabled, boolean capture, Route route) {
        if ((providerName == null) || providerName.isBlank()) {
            throw new IllegalArgumentException("providerName is required");
        }
        this.providerName = providerName;
        this.enabled = Objects.requireNonNull(enabled, "enabled");
        this.capture = capture;
        this.route = route;
    }

    /**
     * @return a builder for the single provider configuring Quarkus's built-in OTLP exporter
     */
    public static DefaultExporterBuilder defaultExporter() {
        return new DefaultExporterBuilder();
    }

    /**
     * @return a builder for an additional provider-specific OTLP HTTP destination
     */
    public static AdditionalExporterBuilder additionalExporter() {
        return new AdditionalExporterBuilder();
    }

    String providerName() {
        return providerName;
    }

    boolean isEnabled() {
        return enabled;
    }

    boolean requestsLangChain4jTracingDefaults() {
        return capture;
    }

    Route route() {
        return route;
    }

    sealed interface Route {
    }

    record DefaultExporter(Class<? extends DefaultOtlpConfigBuilder> configBuilder) implements Route {
    }

    record AdditionalExporter(Class<? extends OtlpDestinationProvider> destinationProvider,
            List<DotName> injectionPoints) implements Route {
    }

    /**
     * Registers defaults for the application-wide Quarkus exporter.
     */
    public static final class DefaultExporterBuilder {
        private String providerName;
        private Boolean enabled;
        private boolean capture;
        private Class<? extends DefaultOtlpConfigBuilder> configBuilder;

        private DefaultExporterBuilder() {
        }

        /**
         * @param providerName unique, non-sensitive name used in diagnostics
         * @return this builder
         */
        public DefaultExporterBuilder providerName(String providerName) {
            this.providerName = providerName;
            return this;
        }

        /**
         * @param enabled effective provider preference, including inherited settings
         * @return this builder
         */
        public DefaultExporterBuilder enabled(boolean enabled) {
            this.enabled = enabled;
            return this;
        }

        /**
         * @param capture whether to request application-wide LangChain4j tracing defaults, false by default
         * @return this builder
         */
        public DefaultExporterBuilder requestLangChain4jTracingDefaults(boolean capture) {
            this.capture = capture;
            return this;
        }

        /**
         * @param configBuilder public configuration builder class with a public no-argument constructor
         * @return this builder
         */
        public DefaultExporterBuilder configBuilder(Class<? extends DefaultOtlpConfigBuilder> configBuilder) {
            this.configBuilder = configBuilder;
            return this;
        }

        /**
         * @return an immutable registration requiring a provider name, explicit preference and configuration builder
         */
        public ProviderOtlpExporterBuildItem build() {
            return new ProviderOtlpExporterBuildItem(providerName, enabled, capture,
                    new DefaultExporter(Objects.requireNonNull(configBuilder, "configBuilder")));
        }
    }

    /**
     * Registers an independent processor and destination.
     */
    public static final class AdditionalExporterBuilder {
        private String providerName;
        private Boolean enabled;
        private boolean capture;
        private Class<? extends OtlpDestinationProvider> destinationProvider;
        private final List<DotName> injectionPoints = new ArrayList<>();

        private AdditionalExporterBuilder() {
        }

        /**
         * @param providerName unique, non-sensitive name used in diagnostics
         * @return this builder
         */
        public AdditionalExporterBuilder providerName(String providerName) {
            this.providerName = providerName;
            return this;
        }

        /**
         * @param enabled effective provider preference, including inherited settings
         * @return this builder
         */
        public AdditionalExporterBuilder enabled(boolean enabled) {
            this.enabled = enabled;
            return this;
        }

        /**
         * @param capture whether to request application-wide LangChain4j tracing defaults, false by default
         * @return this builder
         */
        public AdditionalExporterBuilder requestLangChain4jTracingDefaults(boolean capture) {
            this.capture = capture;
            return this;
        }

        /**
         * @param destinationProvider public destination provider class with a public no-argument constructor
         * @return this builder
         */
        public AdditionalExporterBuilder destinationProvider(Class<? extends OtlpDestinationProvider> destinationProvider) {
            this.destinationProvider = destinationProvider;
            return this;
        }

        /**
         * Appends one provider-specific synthetic injection point. Core supplies the transport dependencies.
         *
         * @param type the type to look up when creating the destination
         * @return this builder
         */
        public AdditionalExporterBuilder addInjectionPoint(DotName type) {
            injectionPoints.add(Objects.requireNonNull(type, "type"));
            return this;
        }

        /**
         * @return an immutable registration requiring a provider name, explicit preference and destination provider
         */
        public ProviderOtlpExporterBuildItem build() {
            return new ProviderOtlpExporterBuildItem(providerName, enabled, capture,
                    new AdditionalExporter(Objects.requireNonNull(destinationProvider, "destinationProvider"),
                            List.copyOf(injectionPoints)));
        }
    }
}
