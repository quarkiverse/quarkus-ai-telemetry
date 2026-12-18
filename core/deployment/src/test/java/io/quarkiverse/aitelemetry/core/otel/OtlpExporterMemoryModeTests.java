package io.quarkiverse.aitelemetry.core.otel;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Test;

import io.opentelemetry.sdk.common.export.MemoryMode;
import io.quarkus.opentelemetry.runtime.config.runtime.exporter.OtlpExporterConfigBuilder;
import io.quarkus.opentelemetry.runtime.config.runtime.exporter.OtlpExporterRuntimeConfig;
import io.smallrye.config.PropertiesConfigSource;
import io.smallrye.config.SmallRyeConfig;
import io.smallrye.config.SmallRyeConfigBuilder;

class OtlpExporterMemoryModeTests {
    private static final String MEMORY_MODE = "quarkus.otel.exporter.otlp.memory-mode";

    @Test
    void fallsBackToImmutableDataWithoutTheQuarkusMapping() {
        var config = new SmallRyeConfigBuilder()
                .build();

        assertThat(OtlpHttpSpanExporterFactory.resolveMemoryMode(config))
                .isEqualTo(MemoryMode.IMMUTABLE_DATA);
    }

    @Test
    void usesTheQuarkusMappedDefault() {
        var config = createOtlpConfig(Map.of());

        assertThat(config.getOptionalValue(MEMORY_MODE, MemoryMode.class))
                .contains(MemoryMode.IMMUTABLE_DATA);
        assertThat(OtlpHttpSpanExporterFactory.resolveMemoryMode(config))
                .isEqualTo(config.getConfigMapping(OtlpExporterRuntimeConfig.class)
                        .memoryMode());
    }

    @Test
    void honorsExplicitReusableData() {
        var config = createOtlpConfig(Map.of(MEMORY_MODE, "reusable-data"));

        assertThat(OtlpHttpSpanExporterFactory.resolveMemoryMode(config))
                .isEqualTo(MemoryMode.REUSABLE_DATA);
    }

    private static SmallRyeConfig createOtlpConfig(Map<String, String> properties) {
        return new OtlpExporterConfigBuilder()
                .configBuilder(new SmallRyeConfigBuilder())
                .addDefaultInterceptors()
                .withMapping(OtlpExporterRuntimeConfig.class)
                .withSources(new PropertiesConfigSource(properties, "test", 100))
                .build();
    }
}
