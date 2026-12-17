package io.quarkiverse.aitelemetry.core.otel;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.stream.Collectors;

import org.eclipse.microprofile.config.spi.ConfigSource;
import org.jboss.logging.Logger;

import io.quarkus.runtime.configuration.ConfigBuilder;
import io.smallrye.config.ConfigSourceContext;
import io.smallrye.config.ConfigSourceFactory;
import io.smallrye.config.ConfigValue;
import io.smallrye.config.PropertiesConfigSource;
import io.smallrye.config.SmallRyeConfigBuilder;

/**
 * Derives defaults for Quarkus's built-in OTLP exporter from a provider's runtime connection settings.
 * Applications can override the endpoint, headers and traces protocol independently.
 * <p>
 * Give the provider subclass a public no-argument constructor. Configuration runs before CDI is available.
 * Each build resolves the inputs again and skips all three defaults if any required value is missing or blank.
 */
public abstract class DefaultOtlpConfigBuilder implements ConfigBuilder {
    private static final Logger LOG = Logger.getLogger("io.quarkiverse.aitelemetry.core.otel.config");
    private static final int SOURCE_ORDINAL = 50;

    private final String sourceName;
    private final Set<String> requiredProperties;

    /**
     * @param sourceName a non-sensitive name identifying the provider in configuration diagnostics and logs
     * @param requiredProperties the names of the connection properties needed to derive the defaults
     */
    protected DefaultOtlpConfigBuilder(String sourceName, Set<String> requiredProperties) {
        this.sourceName = sourceName;
        this.requiredProperties = Set.copyOf(requiredProperties);
    }

    /**
     * @param inputs resolved connection values keyed by required property name, in an immutable map
     * @return the base endpoint for {@code quarkus.otel.exporter.otlp.endpoint}
     */
    protected abstract String endpoint(Map<String, String> inputs);

    /**
     * @param inputs resolved connection values keyed by required property name, in an immutable map
     * @return the serialized request headers for {@code quarkus.otel.exporter.otlp.headers}
     */
    protected abstract String headers(Map<String, String> inputs);

    /**
     * @return the protocol for {@code quarkus.otel.exporter.otlp.traces.protocol}
     */
    protected abstract String protocol();

    /**
     * @param builder the runtime configuration builder
     * @return the builder with the provider's OTLP defaults factory registered
     */
    @Override
    public final SmallRyeConfigBuilder configBuilder(SmallRyeConfigBuilder builder) {
        return builder.withSources(new DefaultOtlpConfigSourceFactory());
    }

    /**
     * @return the priority that determines when Quarkus runs this builder
     */
    @Override
    public final int priority() {
        return Integer.MIN_VALUE + 50;
    }

    private final class DefaultOtlpConfigSourceFactory implements ConfigSourceFactory {
        @Override
        public Iterable<ConfigSource> getConfigSources(ConfigSourceContext context) {
            var inputs = requiredProperties.stream()
                    .map(name -> resolveInput(context, name))
                    .flatMap(Optional::stream)
                    .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, Map.Entry::getValue));

            if (inputs.keySet().equals(requiredProperties)) {
                var defaults = Map.of(
                        "quarkus.otel.exporter.otlp.endpoint", endpoint(inputs),
                        "quarkus.otel.exporter.otlp.headers", headers(inputs),
                        "quarkus.otel.exporter.otlp.traces.protocol", protocol());
                LOG.infof("%s supplied OTLP endpoint, headers and traces protocol defaults", sourceName);
                return List.of(new DefaultOtlpConfigSource(defaults, sourceName));
            } else {
                var missing = requiredProperties.stream()
                        .filter(name -> !inputs.containsKey(name))
                        .sorted()
                        .toList();
                LOG.debugf("%s skipped OTLP defaults because %s had missing or blank values", sourceName, missing);
                return List.of();
            }
        }

        private static Optional<Map.Entry<String, String>> resolveInput(ConfigSourceContext context, String name) {
            return Optional.ofNullable(context.getValue(name))
                    .map(ConfigValue::getValue)
                    .filter(value -> !value.isBlank())
                    .map(value -> Map.entry(name, value));
        }

        @Override
        public OptionalInt getPriority() {
            return OptionalInt.of(Integer.MIN_VALUE + 100);
        }
    }

    // SmallRye copies the supplied map but exposes its mutable key set and ConfigValue map.
    private static final class DefaultOtlpConfigSource extends PropertiesConfigSource {
        private DefaultOtlpConfigSource(Map<String, String> defaults, String sourceName) {
            super(defaults, sourceName, SOURCE_ORDINAL);
        }

        @Override
        public Set<String> getPropertyNames() {
            return Collections.unmodifiableSet(super.getPropertyNames());
        }

        @Override
        public Map<String, ConfigValue> getConfigValueProperties() {
            return Collections.unmodifiableMap(super.getConfigValueProperties());
        }
    }
}
