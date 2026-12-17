package io.quarkiverse.aitelemetry.core.otel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.InstanceOfAssertFactories.type;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import org.jboss.logmanager.Level;
import org.jboss.logmanager.Logger;
import org.jboss.logmanager.formatters.PatternFormatter;
import org.jboss.logmanager.handlers.QueueHandler;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;

import io.smallrye.config.ConfigSourceContext;
import io.smallrye.config.ConfigSourceFactory;
import io.smallrye.config.ConfigValue;
import io.smallrye.config.PropertiesConfigSource;
import io.smallrye.config.SmallRyeConfigBuilder;

class DefaultOtlpConfigBuilderTests {
    private static final String ENDPOINT = "quarkus.otel.exporter.otlp.endpoint";
    private static final String HEADERS = "quarkus.otel.exporter.otlp.headers";
    private static final String PROTOCOL = "quarkus.otel.exporter.otlp.traces.protocol";
    private static final Map<String, String> DEFAULTS = Map.of(
            ENDPOINT, "https://provider.example/otel",
            HEADERS, "X-Example=test",
            PROTOCOL, "http/protobuf");

    @Test
    void preservesBuilderAndFactoryInitializationPriorities() {
        assertThat(exampleBuilder().priority())
                .isEqualTo(Integer.MIN_VALUE + 50);
        assertThat(captureRegisteredFactory().getPriority())
                .hasValue(Integer.MIN_VALUE + 100);
    }

    @Test
    void registersOneSourceWithOnlyTheThreeOtlpDefaults() {
        var connection = exampleConnection();
        var config = exampleBuilder().configBuilder(new SmallRyeConfigBuilder())
                .withSources(connection)
                .build();

        assertThat(config.getConfigSources(PropertiesConfigSource.class))
                .filteredOn(source -> source != connection)
                .singleElement(type(PropertiesConfigSource.class))
                .satisfies(source -> {
                    assertThat(source.getName())
                            .isEqualTo(PropertiesConfigSource.NAME.formatted("ExampleOtlpConfigSource"));
                    assertThat(source.getOrdinal())
                            .isEqualTo(50);
                    assertThat(source.getProperties())
                            .containsExactlyInAnyOrderEntriesOf(DEFAULTS)
                            .isUnmodifiable();
                    assertThat(source.getPropertyNames())
                            .isUnmodifiable();
                    assertThat(source.getConfigValueProperties())
                            .isUnmodifiable();
                });
    }

    @ParameterizedTest
    @MethodSource("applicationOverrides")
    void appliesOnlyExplicitApplicationOverrides(Map<String, String> overrides) {
        var application = new PropertiesConfigSource(overrides, "application", 250);
        var config = exampleBuilder().configBuilder(new SmallRyeConfigBuilder())
                .withSources(exampleConnection(), application)
                .build();

        assertThat(DEFAULTS)
                .allSatisfy((key, value) -> assertThat(config.getValue(key, String.class))
                        .as(key)
                        .isEqualTo(overrides.getOrDefault(key, value)));
    }

    private static Stream<Map<String, String>> applicationOverrides() {
        return Stream.of(
                Map.of(),
                Map.of(ENDPOINT, "https://override.example"),
                Map.of(HEADERS, "X-App=override"),
                Map.of(PROTOCOL, "grpc"),
                Map.of(ENDPOINT, "https://override.example", HEADERS, "X-App=override", PROTOCOL, "grpc"));
    }

    @Test
    void resolvesProfiledInputsAndExpressionsBeforeDerivingDefaults() {
        var connection = new PropertiesConfigSource(Map.of(
                "example.base", "https://other.example",
                "%test.example.base", "https://profile.example",
                "example.token", "${test.token}",
                "test.token", "expanded"), "connection", 250);
        var config = exampleBuilder().configBuilder(new SmallRyeConfigBuilder())
                .withProfile("test")
                .withSources(connection)
                .build();

        assertThat(config.getValue(ENDPOINT, String.class))
                .isEqualTo("https://profile.example/otel");
        assertThat(config.getConfigValue(HEADERS).getRawValue())
                .isEqualTo("X-Example=expanded");
    }

    @Test
    void resolvesFreshConnectionSettingsForEachBuild() {
        var builder = exampleBuilder();
        var first = builder.configBuilder(new SmallRyeConfigBuilder())
                .withSources(exampleConnection())
                .build();
        var second = builder.configBuilder(new SmallRyeConfigBuilder())
                .withSources(new PropertiesConfigSource(Map.of(
                        "example.base", "https://second.example", "example.token", "second"), "connection", 250))
                .build();
        var incomplete = builder.configBuilder(new SmallRyeConfigBuilder())
                .withSources(new PropertiesConfigSource(Map.of("example.base", "https://third.example"), "connection", 250))
                .build();

        assertThat(first.getValue(HEADERS, String.class))
                .isEqualTo("X-Example=test");
        assertThat(second.getValue(ENDPOINT, String.class))
                .isEqualTo("https://second.example/otel");
        assertThat(second.getValue(HEADERS, String.class))
                .isEqualTo("X-Example=second");
        assertThat(DEFAULTS.keySet())
                .allSatisfy(key -> assertThat(incomplete.getOptionalValue(key, String.class))
                        .isEmpty());
    }

    @ParameterizedTest
    @CsvSource({
            ", test",
            "'', test",
            "'  \t ', test",
            "https://provider.example,",
            "https://provider.example, ''",
            "https://provider.example, '  \t '"
    })
    void skipsAllDefaultsWhenEitherInputHasNoValue(String base, String token) {
        var context = mock(ConfigSourceContext.class);
        when(context.getValue("example.base"))
                .thenReturn(connectionValue("example.base", base));
        when(context.getValue("example.token"))
                .thenReturn(connectionValue("example.token", token));

        assertThat(captureRegisteredFactory().getConfigSources(context))
                .isEmpty();
    }

    private static ConfigValue connectionValue(String name, String value) {
        return ConfigValue.builder()
                .withName(name)
                .withValue(value)
                .build();
    }

    @Test
    void skipsAllDefaultsWhenTheContextReturnsNoConfigValue() {
        var context = mock(ConfigSourceContext.class);

        assertThat(captureRegisteredFactory().getConfigSources(context))
                .isEmpty();
    }

    @Test
    void identifiesTheProviderWithoutLoggingConnectionValues() {
        var logger = Logger.getLogger("io.quarkiverse.aitelemetry.core.otel.config");
        var previousLevel = logger.getLevel();
        try (var handler = new QueueHandler()) {
            handler.setFormatter(new PatternFormatter("%s"));
            logger.addHandler(handler);
            logger.setLevel(Level.DEBUG);
            try {
                exampleBuilder().configBuilder(new SmallRyeConfigBuilder())
                        .withSources(exampleConnection())
                        .build();
                exampleBuilder().configBuilder(new SmallRyeConfigBuilder())
                        .withSources(new PropertiesConfigSource(Map.of("example.token", "secret"), "connection", 250))
                        .build();

                assertThat(handler.getQueueAsStrings())
                        .satisfiesExactly(
                                message -> assertThat(message)
                                        .contains("ExampleOtlpConfigSource", "supplied"),
                                message -> assertThat(message)
                                        .contains("ExampleOtlpConfigSource", "skipped", "example.base"))
                        .allSatisfy(message -> assertThat(message)
                                .doesNotContain("provider.example", "X-Example", "test", "secret"));
            } finally {
                logger.removeHandler(handler);
                logger.setLevel(previousLevel);
            }
        }
    }

    private static ConfigSourceFactory captureRegisteredFactory() {
        var builder = mock(SmallRyeConfigBuilder.class);
        var factory = ArgumentCaptor.forClass(ConfigSourceFactory.class);
        exampleBuilder().configBuilder(builder);
        verify(builder).withSources(factory.capture());
        return factory.getValue();
    }

    private static DefaultOtlpConfigBuilder exampleBuilder() {
        return new ExampleOtlpConfigBuilder();
    }

    private static PropertiesConfigSource exampleConnection() {
        return new PropertiesConfigSource(Map.of(
                "example.base", "https://provider.example", "example.token", "test"), "connection", 250);
    }

    public static final class ExampleOtlpConfigBuilder extends DefaultOtlpConfigBuilder {
        public ExampleOtlpConfigBuilder() {
            super("ExampleOtlpConfigSource", Set.of("example.base", "example.token"));
        }

        @Override
        protected String endpoint(Map<String, String> inputs) {
            return "%s/otel".formatted(inputs.get("example.base"));
        }

        @Override
        protected String headers(Map<String, String> inputs) {
            return "X-Example=%s".formatted(inputs.get("example.token"));
        }

        @Override
        protected String protocol() {
            return "http/protobuf";
        }
    }
}
