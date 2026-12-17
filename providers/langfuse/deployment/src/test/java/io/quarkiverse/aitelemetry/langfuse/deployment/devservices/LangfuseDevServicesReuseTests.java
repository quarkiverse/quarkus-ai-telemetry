package io.quarkiverse.aitelemetry.langfuse.deployment.devservices;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import io.quarkiverse.aitelemetry.langfuse.deployment.devservices.config.LangfuseDevServicesMappings;
import io.quarkiverse.aitelemetry.langfuse.testcontainers.config.LangfuseContainerConfig;
import io.quarkus.deployment.builditem.DevServicesComposeProjectBuildItem;
import io.quarkus.runtime.LaunchMode;

class LangfuseDevServicesReuseTests {
    private static final String PREFIX = "quarkus.ai-telemetry.langfuse.devservices.";

    @Test
    void comparesEffectiveContainerSettingsIndependentlyOfDiscovery() {
        var defaults = getOwnedServiceConfig(Map.of());
        var explicit = getOwnedServiceConfig(Map.of(PREFIX + "langfuse.port", "3000", PREFIX + "shared", "false",
                PREFIX + "langfuse.email-from-address", "", PREFIX + "langfuse.smtp-connection-url", ""));

        assertThat(defaults)
                .isInstanceOf(LangfuseContainerConfig.class)
                .isEqualTo(explicit)
                .hasSameHashCodeAs(explicit);
    }

    @Test
    void snapshotsEnvironmentVariablesWhenBuildingTheStack() {
        var builder = LangfuseContainerConfig.builder();
        builder.worker()
                .containerEnv("EXTRA", "initial");
        var config = builder.build();

        builder.worker()
                .containerEnv("EXTRA", "changed");

        assertThat(config.worker()
                .containerEnv())
                .containsOnly(Map.entry("EXTRA", "initial"))
                .isUnmodifiable();
        assertThat(config)
                .isNotEqualTo(builder.build());
    }

    @Test
    void redactsTheStackAndComponentSettingsInStringRepresentations() {
        var config = LangfuseContainerConfig.builder()
                .worker()
                .containerEnv("TOKEN", "secret")
                .and()
                .build();

        assertThat(List.of(config, config.langfuse(), config.postgres(), config.clickhouse(),
                config.redis(), config.minio(), config.worker()))
                .allSatisfy(settings -> assertThat(settings)
                        .hasToString("%s[redacted]".formatted(settings.getClass().getSimpleName())));
    }

    @ParameterizedTest
    @CsvSource({
            "langfuse.image-name, web:custom",
            "langfuse.port, 3001",
            "langfuse.startup-timeout, 4m",
            "langfuse.init-org-id, org",
            "langfuse.init-org-name, organization",
            "langfuse.init-project-id, project",
            "langfuse.init-project-name, custom",
            "langfuse.public-key, pk-lf-custom",
            "langfuse.secret-key, sk-lf-custom",
            "langfuse.init-user-email, dev@example.org",
            "langfuse.init-user-name, developer",
            "langfuse.init-user-password, custom",
            "langfuse.enable-experimental-features, true",
            "langfuse.batch-export-enabled, true",
            "langfuse.ingestion-queue-delay, 5s",
            "langfuse.ingestion-clickhouse-write-interval, 1s",
            "langfuse.email-from-address, sender@example.org",
            "langfuse.smtp-connection-url, smtp://example.org",
            "langfuse.container-env.EXTRA, web",
            "postgres.image-name, postgres:custom",
            "postgres.username, developer",
            "postgres.password, custom",
            "postgres.database-name, custom",
            "postgres.container-env.EXTRA, postgres",
            "clickhouse.image-name, clickhouse:custom",
            "clickhouse.username, developer",
            "clickhouse.password, custom",
            "clickhouse.database-name, custom",
            "clickhouse.container-env.EXTRA, clickhouse",
            "redis.image-name, redis:custom",
            "redis.password, custom",
            "redis.tls-enabled, true",
            "redis.container-env.EXTRA, redis",
            "minio.image-name, minio:custom",
            "minio.root-user, developer",
            "minio.root-password, custom",
            "minio.bucket-name, custom",
            "minio.container-env.EXTRA, minio",
            "worker.image-name, worker:custom",
            "worker.container-env.EXTRA, worker"
    })
    void changesTheReuseKeyWhenAStackSettingChanges(String property, String value) {
        var defaults = getOwnedServiceConfig(Map.of());
        var changed = getOwnedServiceConfig(Map.of(PREFIX + property, value));

        assertThat(changed)
                .isNotEqualTo(defaults);
    }

    private static Object getOwnedServiceConfig(Map<String, String> properties) {
        var config = LangfuseDevServicesMappings.fromProperties(properties)
                .langfuse();

        return LangfuseDevServicesProcessor.discoverOrCreateLangfuseService(new DevServicesComposeProjectBuildItem(),
                config, LaunchMode.TEST)
                .getServiceConfig();
    }
}
