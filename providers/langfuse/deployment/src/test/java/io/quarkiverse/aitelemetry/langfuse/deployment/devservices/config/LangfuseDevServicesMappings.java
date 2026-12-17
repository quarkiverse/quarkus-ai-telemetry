package io.quarkiverse.aitelemetry.langfuse.deployment.devservices.config;

import java.time.Duration;
import java.util.Map;

import io.quarkiverse.aitelemetry.core.deployment.config.AiTelemetryBuildTimeConfig;
import io.quarkiverse.aitelemetry.core.deployment.config.AiTelemetryDevServicesConfig;
import io.quarkiverse.aitelemetry.langfuse.deployment.config.LangfuseBuildTimeConfig;
import io.quarkus.runtime.configuration.DurationConverter;
import io.smallrye.config.PropertiesConfigSource;
import io.smallrye.config.SmallRyeConfigBuilder;

public record LangfuseDevServicesMappings(AiTelemetryDevServicesConfig global, LangfuseDevServicesConfig langfuse) {
    public static LangfuseDevServicesMappings fromProperties(Map<String, String> properties) {
        var config = new SmallRyeConfigBuilder()
                .addDefaultInterceptors()
                .withConverter(Duration.class, 100, new DurationConverter())
                .withMapping(AiTelemetryBuildTimeConfig.class)
                .withMapping(LangfuseBuildTimeConfig.class)
                .withSources(new PropertiesConfigSource(properties, "test", 100))
                .build();

        return new LangfuseDevServicesMappings(
                config.getConfigMapping(AiTelemetryBuildTimeConfig.class)
                        .devservices(),
                config.getConfigMapping(LangfuseBuildTimeConfig.class)
                        .devservices());
    }
}
