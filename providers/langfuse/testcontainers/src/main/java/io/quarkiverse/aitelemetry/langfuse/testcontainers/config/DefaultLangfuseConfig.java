package io.quarkiverse.aitelemetry.langfuse.testcontainers.config;

import java.time.Duration;
import java.util.Map;
import java.util.Optional;

record DefaultLangfuseConfig(
        String image,
        int port,
        Duration startupTimeout,
        String initOrgId,
        String initOrgName,
        String initProjectId,
        String initProjectName,
        String initProjectPublicKey,
        String initProjectSecretKey,
        String initUserEmail,
        String initUserName,
        String initUserPassword,
        boolean enableExperimentalFeatures,
        boolean batchExportEnabled,
        Optional<Duration> ingestionQueueDelay,
        Optional<Duration> ingestionClickhouseWriteInterval,
        String emailFromAddress,
        String smtpConnectionUrl,
        Map<String, String> containerEnv) implements LangfuseConfig {
    DefaultLangfuseConfig {
        containerEnv = Map.copyOf(containerEnv);
    }

    DefaultLangfuseConfig(Builder builder) {
        this(
                builder.image,
                builder.port,
                builder.startupTimeout,
                builder.initOrgId,
                builder.initOrgName,
                builder.initProjectId,
                builder.initProjectName,
                builder.initProjectPublicKey,
                builder.initProjectSecretKey,
                builder.initUserEmail,
                builder.initUserName,
                builder.initUserPassword,
                builder.enableExperimentalFeatures,
                builder.batchExportEnabled,
                Optional.ofNullable(builder.ingestionQueueDelay),
                Optional.ofNullable(builder.ingestionClickhouseWriteInterval),
                builder.emailFromAddress,
                builder.smtpConnectionUrl,
                builder.containerEnv);
    }

    @Override
    public String toString() {
        return "DefaultLangfuseConfig[redacted]";
    }
}
