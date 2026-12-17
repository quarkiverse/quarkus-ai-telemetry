package io.quarkiverse.aitelemetry.langfuse.testcontainers.config;

import java.util.Map;

record DefaultWorkerConfig(
        String image,
        Map<String, String> containerEnv) implements WorkerConfig {
    DefaultWorkerConfig {
        containerEnv = Map.copyOf(containerEnv);
    }

    DefaultWorkerConfig(Builder builder) {
        this(builder.image, builder.containerEnv);
    }

    @Override
    public String toString() {
        return "DefaultWorkerConfig[redacted]";
    }
}
