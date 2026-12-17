package io.quarkiverse.aitelemetry.langfuse.testcontainers.config;

import java.util.Map;

record DefaultPostgresConfig(
        String image,
        String username,
        String password,
        String databaseName,
        Map<String, String> containerEnv) implements PostgresConfig {
    DefaultPostgresConfig {
        containerEnv = Map.copyOf(containerEnv);
    }

    DefaultPostgresConfig(Builder builder) {
        this(builder.image, builder.username, builder.password, builder.databaseName, builder.containerEnv);
    }

    @Override
    public String toString() {
        return "DefaultPostgresConfig[redacted]";
    }
}
