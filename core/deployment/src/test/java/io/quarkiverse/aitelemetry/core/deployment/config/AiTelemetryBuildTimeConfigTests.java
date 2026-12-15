package io.quarkiverse.aitelemetry.core.deployment.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Test;

import io.smallrye.config.PropertiesConfigSource;
import io.smallrye.config.SmallRyeConfigBuilder;

class AiTelemetryBuildTimeConfigTests {
    @Test
    void enablesAllSettingsByDefault() {
        var config = createBuildTimeConfig(Map.of());

        assertThat(config.devservices()
                .enabled())
                .isTrue();
        assertThat(config.devservices()
                .shared())
                .isTrue();
        assertThat(config.otel()
                .enabled())
                .isTrue();
        assertThat(config.langchain4j()
                .tracing()
                .defaultsEnabled())
                .isTrue();
    }

    @Test
    void disablesDevServicesWithoutChangingSharing() {
        var config = createBuildTimeConfig(Map.of("quarkus.ai-telemetry.devservices.enabled", "false"));

        assertThat(config.devservices()
                .enabled())
                .isFalse();
        assertThat(config.devservices()
                .shared())
                .isTrue();
    }

    @Test
    void disablesSharingWithoutDisablingDevServices() {
        var config = createBuildTimeConfig(Map.of("quarkus.ai-telemetry.devservices.shared", "false"));

        assertThat(config.devservices()
                .shared())
                .isFalse();
        assertThat(config.devservices()
                .enabled())
                .isTrue();
    }

    @Test
    void honorsExplicitlyDisabledAiTelemetryTracing() {
        var config = createBuildTimeConfig(Map.of("quarkus.ai-telemetry.otel.enabled", "false"));

        assertThat(config.otel()
                .enabled())
                .isFalse();
        assertThat(config.langchain4j()
                .tracing()
                .defaultsEnabled())
                .isTrue();
    }

    @Test
    void inheritsDisabledOpenTelemetryFromQuarkus() {
        var config = createBuildTimeConfig(Map.of("quarkus.otel.enabled", "false"));

        assertThat(config.otel()
                .enabled())
                .isFalse();
    }

    @Test
    void retainsExplicitTracingPreferenceWhenQuarkusDisablesOpenTelemetry() {
        var config = createBuildTimeConfig(Map.of(
                "quarkus.otel.enabled", "false",
                "quarkus.ai-telemetry.otel.enabled", "true"));

        assertThat(config.otel()
                .enabled())
                .isTrue();
    }

    @Test
    void disablesLangChain4jCaptureDefaultsWithoutChangingTheTracingPreference() {
        var config = createBuildTimeConfig(Map.of("quarkus.ai-telemetry.langchain4j.tracing.defaults-enabled", "false"));

        assertThat(config.langchain4j()
                .tracing()
                .defaultsEnabled())
                .isFalse();
        assertThat(config.otel()
                .enabled())
                .isTrue();
    }

    private static AiTelemetryBuildTimeConfig createBuildTimeConfig(Map<String, String> properties) {
        return new SmallRyeConfigBuilder()
                .addDefaultInterceptors()
                .withMapping(AiTelemetryBuildTimeConfig.class)
                .withSources(new PropertiesConfigSource(properties, "test", 100))
                .build()
                .getConfigMapping(AiTelemetryBuildTimeConfig.class);
    }
}
