package io.quarkiverse.aitelemetry.core.deployment;

import java.util.Map;

import io.quarkiverse.aitelemetry.core.config.AiTelemetryConfig;
import io.quarkiverse.aitelemetry.core.config.ExportTarget;
import io.quarkiverse.aitelemetry.core.config.ProviderOtelConfig;
import io.quarkiverse.aitelemetry.core.deployment.config.AiTelemetryBuildTimeConfig;
import io.quarkiverse.aitelemetry.core.deployment.config.ProviderDevServicesConfig;
import io.quarkus.runtime.annotations.ConfigPhase;
import io.quarkus.runtime.annotations.ConfigRoot;
import io.smallrye.config.ConfigMapping;
import io.smallrye.config.PropertiesConfigSource;
import io.smallrye.config.SmallRyeConfig;
import io.smallrye.config.SmallRyeConfigBuilder;
import io.smallrye.config.WithDefault;

final class ExampleProvider {
    static final String BASE_URL_KEY = "example.base-url";

    private ExampleProvider() {
    }

    @ConfigRoot(phase = ConfigPhase.BUILD_TIME)
    @ConfigMapping(prefix = "quarkus.ai-telemetry.example")
    interface BuildTimeConfig {
        DevServices devservices();

        OpenTelemetry otel();

        interface DevServices extends ProviderDevServicesConfig {
            @Override
            @WithDefault("example")
            String serviceName();
        }

        interface OpenTelemetry {
            @WithDefault("${quarkus.ai-telemetry.otel.enabled}")
            boolean enabled();

            @WithDefault("${quarkus.ai-telemetry.otel.export-target}")
            ExportTarget exportTarget();
        }
    }

    @ConfigRoot(phase = ConfigPhase.RUN_TIME)
    @ConfigMapping(prefix = "quarkus.ai-telemetry.example")
    public interface RuntimeConfig {
        OpenTelemetry otel();

        interface OpenTelemetry extends ProviderOtelConfig {
        }
    }

    static BuildTimeConfig createBuildTimeConfig(Map<String, String> properties) {
        return createBuildTimeMappings(properties)
                .getConfigMapping(BuildTimeConfig.class);
    }

    static SmallRyeConfig createBuildTimeMappings(Map<String, String> properties) {
        return new SmallRyeConfigBuilder()
                .addDefaultInterceptors()
                .withMapping(AiTelemetryBuildTimeConfig.class)
                .withMapping(BuildTimeConfig.class)
                .withSources(new PropertiesConfigSource(properties, "test", 100))
                .build();
    }

    static RuntimeConfig createRuntimeConfig(Map<String, String> properties) {
        return createRuntimeMappings(properties)
                .getConfigMapping(RuntimeConfig.class);
    }

    static SmallRyeConfig createRuntimeMappings(Map<String, String> properties) {
        return new SmallRyeConfigBuilder()
                .addDefaultInterceptors()
                .withMapping(AiTelemetryConfig.class)
                .withMapping(RuntimeConfig.class)
                .withSources(new PropertiesConfigSource(properties, "test", 100))
                .build();
    }
}
