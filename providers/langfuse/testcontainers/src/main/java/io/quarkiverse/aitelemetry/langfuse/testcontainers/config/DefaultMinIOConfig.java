package io.quarkiverse.aitelemetry.langfuse.testcontainers.config;

import java.util.Map;

record DefaultMinIOConfig(
        String image,
        String rootUser,
        String rootPassword,
        String bucketName,
        Map<String, String> containerEnv) implements MinIOConfig {
    DefaultMinIOConfig {
        containerEnv = Map.copyOf(containerEnv);
    }

    DefaultMinIOConfig(Builder builder) {
        this(builder.image, builder.rootUser, builder.rootPassword, builder.bucketName, builder.containerEnv);
    }

    @Override
    public String toString() {
        return "DefaultMinIOConfig[redacted]";
    }
}
