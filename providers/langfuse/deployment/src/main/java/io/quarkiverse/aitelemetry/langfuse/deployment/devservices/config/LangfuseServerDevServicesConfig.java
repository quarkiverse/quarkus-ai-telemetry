package io.quarkiverse.aitelemetry.langfuse.deployment.devservices.config;

import java.time.Duration;
import java.util.Map;
import java.util.Optional;

import io.quarkiverse.aitelemetry.langfuse.testcontainers.config.LangfuseConfig;
import io.quarkus.runtime.annotations.ConfigGroup;
import io.smallrye.config.WithDefault;

@ConfigGroup
public interface LangfuseServerDevServicesConfig {
    /**
     * The Langfuse release to run, shared by the Langfuse web server and the Langfuse worker.
     * <p>
     * Both containers must run the same release, so this is the only property needed to move them.
     * It is used by the default value of {@code image-name} here and of
     * {@code quarkus.ai-telemetry.langfuse.devservices.worker.image-name}. Setting either {@code image-name}
     * explicitly takes precedence over this property for that container.
     * <p>
     * The default is the release whose OpenAPI specification the client was generated from.
     */
    @WithDefault(LangfuseConfig.SERVER_VERSION)
    String imageVersion();

    /**
     * The container image name to use for the Langfuse web server.
     * <p>
     * Defaults to the official image at the release set by {@code image-version}.
     */
    @WithDefault(LangfuseConfig.IMAGE_REPOSITORY + ":${quarkus.ai-telemetry.langfuse.devservices.langfuse.image-version}")
    String imageName();

    /**
     * The port the Langfuse web server listens on inside the container.
     * Dev Services uses this port for label and Compose discovery and reports the mapped
     * host port in the API and dashboard URLs. A custom image must listen on this port.
     */
    @WithDefault("" + LangfuseConfig.DEFAULT_PORT)
    int port();

    /**
     * The public API key for the initial project. Langfuse 4.96.0 and later require the {@code pk-lf-} prefix.
     */
    @WithDefault("pk-lf-quarkus")
    String publicKey();

    /**
     * The secret API key for the initial project. Langfuse 4.96.0 and later require the {@code sk-lf-} prefix.
     */
    @WithDefault("sk-lf-quarkus")
    String secretKey();

    /**
     * Maximum duration to wait for the Langfuse container to start up.
     */
    @WithDefault("${quarkus.devservices.timeout:PT3M}")
    Duration startupTimeout();

    /**
     * The organization ID to initialize in the Langfuse instance.
     */
    @WithDefault("quarkus")
    String initOrgId();

    /**
     * The organization name to initialize in the Langfuse instance.
     */
    @WithDefault("Quarkus Dev Org")
    String initOrgName();

    /**
     * The project ID to initialize in the Langfuse instance.
     */
    @WithDefault("quarkus-dev-project")
    String initProjectId();

    /**
     * The project name to initialize in the Langfuse instance.
     */
    @WithDefault("quarkus-dev")
    String initProjectName();

    /**
     * The user email to initialize in the Langfuse instance.
     */
    @WithDefault("quarkus@quarkus.io")
    String initUserEmail();

    /**
     * The user name to initialize in the Langfuse instance.
     */
    @WithDefault("quarkus")
    String initUserName();

    /**
     * The password for the initial Langfuse UI user.
     */
    @WithDefault("quarkuslangfuse")
    String initUserPassword();

    /**
     * Whether to enable experimental features in Langfuse.
     */
    @WithDefault("false")
    boolean enableExperimentalFeatures();

    /**
     * Whether to enable batch export in Langfuse.
     */
    @WithDefault("false")
    boolean batchExportEnabled();

    /**
     * The delay between ingestion queue processing cycles.
     */
    Optional<Duration> ingestionQueueDelay();

    /**
     * The interval between ClickHouse write flushes for ingested events.
     */
    Optional<Duration> ingestionClickhouseWriteInterval();

    /**
     * The email "from" address for Langfuse email notifications.
     */
    Optional<String> emailFromAddress();

    /**
     * The SMTP connection URL for Langfuse email notifications.
     */
    Optional<String> smtpConnectionUrl();

    /**
     * Environment variables that are passed to the Langfuse web server container.
     */
    Map<String, String> containerEnv();
}
