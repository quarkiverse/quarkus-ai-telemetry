package io.quarkiverse.aitelemetry.core.deployment;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import io.quarkiverse.aitelemetry.core.config.SpanFilterType;
import io.quarkiverse.aitelemetry.core.deployment.config.AiTelemetryBuildTimeConfig;

class ProviderConfigInheritanceTests {
    @Test
    void inheritsBuiltInDefaultsWithoutAnySettings() {
        var config = ExampleProvider.createBuildTimeConfig(Map.of());

        assertThat(config.devservices()
                .enabled())
                .isTrue();
        assertThat(config.devservices()
                .shared())
                .isTrue();
        assertThat(config.devservices()
                .serviceName())
                .isEqualTo("example");
        assertThat(config.otel()
                .enabled())
                .isTrue();
        assertThat(ExampleProvider.createRuntimeConfig(Map.of())
                .otel()
                .spanFilter())
                .isEqualTo(SpanFilterType.AI_ONLY);
    }

    @ParameterizedTest
    @CsvSource({
            "false, true, true",
            "true, false, true",
            "true, true, false"
    })
    void inheritsGlobalPreferencesIndependently(boolean isDevServicesEnabled, boolean isShared, boolean isTracingEnabled) {
        var config = ExampleProvider.createBuildTimeConfig(Map.of(
                "quarkus.ai-telemetry.devservices.enabled", Boolean.toString(isDevServicesEnabled),
                "quarkus.ai-telemetry.devservices.shared", Boolean.toString(isShared),
                "quarkus.ai-telemetry.otel.enabled", Boolean.toString(isTracingEnabled)));

        assertThat(config.devservices()
                .enabled())
                .isEqualTo(isDevServicesEnabled);
        assertThat(config.devservices()
                .shared())
                .isEqualTo(isShared);
        assertThat(config.otel()
                .enabled())
                .isEqualTo(isTracingEnabled);
    }

    @Test
    void inheritsQuarkusOpenTelemetryDisablementThroughTheGlobalDefault() {
        var config = ExampleProvider.createBuildTimeConfig(Map.of("quarkus.otel.enabled", "false"));

        assertThat(config.otel()
                .enabled())
                .isFalse();
    }

    @ParameterizedTest
    @MethodSource("devServicesEnablementSettings")
    void resolvesDevServicesEnablementIndependentlyOfSharing(Map<String, String> properties,
            boolean expectedGlobal, boolean expectedProvider) {
        var config = ExampleProvider.createBuildTimeMappings(properties);
        var global = config.getConfigMapping(AiTelemetryBuildTimeConfig.class)
                .devservices();
        var provider = config.getConfigMapping(ExampleProvider.BuildTimeConfig.class)
                .devservices();

        assertThat(global.enabled())
                .isEqualTo(expectedGlobal);
        assertThat(global.shared())
                .isTrue();
        assertThat(provider.enabled())
                .isEqualTo(expectedProvider);
        assertThat(provider.shared())
                .isTrue();
    }

    @ParameterizedTest
    @MethodSource("devServicesSharingSettings")
    void resolvesDevServicesSharingIndependentlyOfEnablement(Map<String, String> properties,
            boolean expectedGlobal, boolean expectedProvider) {
        var config = ExampleProvider.createBuildTimeMappings(properties);
        var global = config.getConfigMapping(AiTelemetryBuildTimeConfig.class)
                .devservices();
        var provider = config.getConfigMapping(ExampleProvider.BuildTimeConfig.class)
                .devservices();

        assertThat(global.shared())
                .isEqualTo(expectedGlobal);
        assertThat(global.enabled())
                .isTrue();
        assertThat(provider.shared())
                .isEqualTo(expectedProvider);
        assertThat(provider.enabled())
                .isTrue();
    }

    private static Stream<Arguments> devServicesEnablementSettings() {
        return devServicesFlagSettings("quarkus.ai-telemetry.devservices.enabled",
                "quarkus.ai-telemetry.example.devservices.enabled");
    }

    private static Stream<Arguments> devServicesSharingSettings() {
        return devServicesFlagSettings("quarkus.ai-telemetry.devservices.shared",
                "quarkus.ai-telemetry.example.devservices.shared");
    }

    private static Stream<Arguments> devServicesFlagSettings(String globalKey, String providerKey) {
        return Stream.of(
                Arguments.of(Map.of(), true, true),
                Arguments.of(Map.of(globalKey, "false"), false, false),
                Arguments.of(Map.of(globalKey, "true"), true, true),
                Arguments.of(Map.of(globalKey, "false", providerKey, "true"), false, true),
                Arguments.of(Map.of(globalKey, "true", providerKey, "false"), true, false),
                Arguments.of(Map.of(providerKey, "false"), true, false));
    }

    @Test
    void overridesTheExampleServiceNameWithoutChangingSharing() {
        var provider = ExampleProvider.createBuildTimeConfig(Map.of(
                "quarkus.ai-telemetry.example.devservices.service-name", "example-west"));
        var services = provider.devservices();

        assertThat(services.serviceName())
                .isEqualTo("example-west");
        assertThat(services.shared())
                .isTrue();
    }

    @ParameterizedTest
    @CsvSource({
            "true, false",
            "false, true"
    })
    void overridesGlobalTracingPreference(boolean isGlobalEnabled, boolean isProviderEnabled) {
        var config = ExampleProvider.createBuildTimeConfig(Map.of(
                "quarkus.ai-telemetry.otel.enabled", Boolean.toString(isGlobalEnabled),
                "quarkus.ai-telemetry.example.otel.enabled", Boolean.toString(isProviderEnabled)));

        assertThat(config.otel()
                .enabled())
                .isEqualTo(isProviderEnabled);
    }

    @Test
    void keepsLangChain4jCaptureDefaultsDisabledWhenTheProviderOptsIntoTracing() {
        var config = ExampleProvider.createBuildTimeMappings(Map.of(
                "quarkus.ai-telemetry.langchain4j.tracing.defaults-enabled", "false",
                "quarkus.ai-telemetry.example.otel.enabled", "true"));

        assertThat(config.getConfigMapping(ExampleProvider.BuildTimeConfig.class)
                .otel()
                .enabled())
                .isTrue();
        assertThat(config.getConfigMapping(AiTelemetryBuildTimeConfig.class)
                .langchain4j()
                .tracing()
                .defaultsEnabled())
                .isFalse();
    }

    @Test
    void inheritsTheGlobalSpanFilter() {
        var config = ExampleProvider.createRuntimeConfig(Map.of("quarkus.ai-telemetry.otel.span-filter", "ALL"));

        assertThat(config.otel()
                .spanFilter())
                .isEqualTo(SpanFilterType.ALL);
    }

    @ParameterizedTest
    @CsvSource({
            "ALL, AI_ONLY",
            "AI_ONLY, ALL"
    })
    void overridesTheGlobalSpanFilter(SpanFilterType globalFilter, SpanFilterType providerFilter) {
        var config = ExampleProvider.createRuntimeConfig(Map.of(
                "quarkus.ai-telemetry.otel.span-filter", globalFilter.name(),
                "quarkus.ai-telemetry.example.otel.span-filter", providerFilter.name()));

        assertThat(config.otel()
                .spanFilter())
                .isEqualTo(providerFilter);
    }
}
