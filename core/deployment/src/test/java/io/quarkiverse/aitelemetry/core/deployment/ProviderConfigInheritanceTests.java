package io.quarkiverse.aitelemetry.core.deployment;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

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
    @CsvSource({
            "true, false",
            "false, true"
    })
    void overridesGlobalDevServicesEnablement(boolean isGlobalEnabled, boolean isProviderEnabled) {
        var config = ExampleProvider.createBuildTimeConfig(Map.of(
                "quarkus.ai-telemetry.devservices.enabled", Boolean.toString(isGlobalEnabled),
                "quarkus.ai-telemetry.example.devservices.enabled", Boolean.toString(isProviderEnabled)));

        assertThat(config.devservices()
                .enabled())
                .isEqualTo(isProviderEnabled);
    }

    @ParameterizedTest
    @CsvSource({
            "true, false",
            "false, true"
    })
    void overridesGlobalDevServicesSharing(boolean isGlobalShared, boolean isProviderShared) {
        var config = ExampleProvider.createBuildTimeConfig(Map.of(
                "quarkus.ai-telemetry.devservices.shared", Boolean.toString(isGlobalShared),
                "quarkus.ai-telemetry.example.devservices.shared", Boolean.toString(isProviderShared)));

        assertThat(config.devservices()
                .shared())
                .isEqualTo(isProviderShared);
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
