package io.quarkiverse.aitelemetry.core.deployment.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.util.Map;

import org.junit.jupiter.api.Test;

import io.quarkiverse.aitelemetry.core.config.AiTelemetryConfig;
import io.quarkiverse.aitelemetry.core.config.SpanFilterType;
import io.smallrye.config.ConfigValidationException;
import io.smallrye.config.PropertiesConfigSource;
import io.smallrye.config.SmallRyeConfigBuilder;

class AiTelemetryConfigTests {
    private static final String SPAN_FILTER = "quarkus.ai-telemetry.otel.span-filter";

    @Test
    void defaultsToAiOnlySpanFiltering() {
        var config = createRuntimeConfig(Map.of());

        assertThat(config.otel()
                .spanFilter())
                .isEqualTo(SpanFilterType.AI_ONLY);
    }

    @Test
    void mapsTheExplicitAllSpanFilter() {
        var config = createRuntimeConfig(Map.of(SPAN_FILTER, "ALL"));

        assertThat(config.otel()
                .spanFilter())
                .isEqualTo(SpanFilterType.ALL);
    }

    @Test
    void rejectsUnsupportedSpanFilters() {
        assertThatExceptionOfType(ConfigValidationException.class)
                .isThrownBy(() -> createRuntimeConfig(Map.of(SPAN_FILTER, "NONE")))
                .withMessageContaining(SPAN_FILTER);
    }

    private static AiTelemetryConfig createRuntimeConfig(Map<String, String> properties) {
        return new SmallRyeConfigBuilder()
                .addDefaultInterceptors()
                .withMapping(AiTelemetryConfig.class)
                .withSources(new PropertiesConfigSource(properties, "test", 100))
                .build()
                .getConfigMapping(AiTelemetryConfig.class);
    }
}
