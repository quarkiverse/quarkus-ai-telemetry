package io.quarkiverse.aitelemetry.langfuse.testcontainers.config;

import java.util.Map;

record DefaultClickHouseConfig(
        String image,
        String username,
        String password,
        String databaseName,
        Map<String, String> containerEnv) implements ClickHouseConfig {
    DefaultClickHouseConfig {
        containerEnv = Map.copyOf(containerEnv);
    }

    DefaultClickHouseConfig(Builder builder) {
        this(builder.image, builder.username, builder.password, builder.databaseName, builder.containerEnv);
    }

    @Override
    public String toString() {
        return "DefaultClickHouseConfig[redacted]";
    }
}
