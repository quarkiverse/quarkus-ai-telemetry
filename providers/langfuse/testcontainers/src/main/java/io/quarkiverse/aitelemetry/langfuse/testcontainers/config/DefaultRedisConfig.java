package io.quarkiverse.aitelemetry.langfuse.testcontainers.config;

import java.util.Map;

record DefaultRedisConfig(
        String image,
        String password,
        boolean tlsEnabled,
        Map<String, String> containerEnv) implements RedisConfig {
    DefaultRedisConfig {
        containerEnv = Map.copyOf(containerEnv);
    }

    DefaultRedisConfig(Builder builder) {
        this(builder.image, builder.password, builder.tlsEnabled, builder.containerEnv);
    }

    @Override
    public String toString() {
        return "DefaultRedisConfig[redacted]";
    }
}
