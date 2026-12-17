package io.quarkiverse.aitelemetry.langfuse.testcontainers.config;

/**
 * Default implementation of {@link LangfuseContainerConfig}.
 *
 * @author Eric Deandrea
 */
record DefaultLangfuseContainerConfig(
        LangfuseConfig langfuse,
        PostgresConfig postgres,
        ClickHouseConfig clickhouse,
        RedisConfig redis,
        MinIOConfig minio,
        WorkerConfig worker) implements LangfuseContainerConfig {
    DefaultLangfuseContainerConfig(Builder builder) {
        this(builder.langfuse.build(), builder.postgres.build(), builder.clickhouse.build(), builder.redis.build(),
                builder.minio.build(), builder.worker.build());
    }

    @Override
    public String toString() {
        return "DefaultLangfuseContainerConfig[redacted]";
    }
}
