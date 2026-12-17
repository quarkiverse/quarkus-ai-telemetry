package io.quarkiverse.aitelemetry.langfuse.deployment.devservices.config;

import io.quarkiverse.aitelemetry.core.deployment.config.ProviderDevServicesConfig;
import io.quarkiverse.aitelemetry.langfuse.testcontainers.config.LangfuseContainerConfig;
import io.quarkus.runtime.annotations.ConfigGroup;
import io.smallrye.config.WithDefault;

/**
 * Build-time settings for Langfuse Dev Services.
 */
@ConfigGroup
public interface LangfuseDevServicesConfig extends ProviderDevServicesConfig {
    /**
     * The service name Quarkus uses for the {@code io.quarkus.devservice} label on a new
     * Langfuse container in dev mode. When sharing is enabled, discovery matches this value
     * on either {@code io.quarkus.devservice} or {@code quarkus-dev-service-langfuse}.
     * Compose discovery is independent of this name.
     */
    @Override
    @WithDefault("langfuse")
    String serviceName();

    /**
     * Langfuse web server configuration.
     */
    LangfuseServerDevServicesConfig langfuse();

    /**
     * PostgreSQL database configuration.
     */
    PostgresDevServicesConfig postgres();

    /**
     * ClickHouse analytics database configuration.
     */
    ClickHouseDevServicesConfig clickhouse();

    /**
     * Redis cache configuration.
     */
    RedisDevServicesConfig redis();

    /**
     * MinIO object storage configuration.
     */
    MinIODevServicesConfig minio();

    /**
     * Langfuse worker configuration.
     */
    WorkerDevServicesConfig worker();

    /**
     * Converts this Quarkus configuration into a {@link LangfuseContainerConfig}
     * for the Langfuse Dev Services container.
     *
     * @return a new {@link LangfuseContainerConfig} built from the current configuration
     */
    default LangfuseContainerConfig toLangfuseContainerConfig() {
        var builder = LangfuseContainerConfig.builder();

        var lf = langfuse();
        var lfBuilder = builder.langfuse()
                .image(lf.imageName())
                .port(lf.port())
                .startupTimeout(lf.startupTimeout())
                .initProjectPublicKey(lf.publicKey())
                .initProjectSecretKey(lf.secretKey())
                .initOrgId(lf.initOrgId())
                .initOrgName(lf.initOrgName())
                .initProjectId(lf.initProjectId())
                .initProjectName(lf.initProjectName())
                .initUserEmail(lf.initUserEmail())
                .initUserName(lf.initUserName())
                .initUserPassword(lf.initUserPassword())
                .enableExperimentalFeatures(lf.enableExperimentalFeatures())
                .batchExportEnabled(lf.batchExportEnabled())
                .containerEnv(lf.containerEnv());

        lf.ingestionQueueDelay().ifPresent(lfBuilder::ingestionQueueDelay);
        lf.ingestionClickhouseWriteInterval().ifPresent(lfBuilder::ingestionClickhouseWriteInterval);
        lf.emailFromAddress().ifPresent(lfBuilder::emailFromAddress);
        lf.smtpConnectionUrl().ifPresent(lfBuilder::smtpConnectionUrl);

        var pg = postgres();
        builder.postgres()
                .image(pg.imageName())
                .username(pg.username())
                .password(pg.password())
                .databaseName(pg.databaseName())
                .containerEnv(pg.containerEnv());

        var ch = clickhouse();
        builder.clickhouse()
                .image(ch.imageName())
                .username(ch.username())
                .password(ch.password())
                .databaseName(ch.databaseName())
                .containerEnv(ch.containerEnv());

        var rd = redis();
        builder.redis()
                .image(rd.imageName())
                .password(rd.password())
                .tlsEnabled(rd.tlsEnabled())
                .containerEnv(rd.containerEnv());

        var mi = minio();
        builder.minio()
                .image(mi.imageName())
                .rootUser(mi.rootUser())
                .rootPassword(mi.rootPassword())
                .bucketName(mi.bucketName())
                .containerEnv(mi.containerEnv());

        var wk = worker();
        builder.worker()
                .image(wk.imageName())
                .containerEnv(wk.containerEnv());

        return builder.build();
    }
}
