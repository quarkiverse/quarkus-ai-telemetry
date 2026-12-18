package io.quarkiverse.aitelemetry.langfuse.config;

import static io.quarkus.runtime.annotations.ConfigPhase.RUN_TIME;

import java.time.Duration;

import io.quarkus.runtime.annotations.ConfigRoot;
import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithDefault;

@ConfigRoot(phase = RUN_TIME)
@ConfigMapping(prefix = "quarkus.ai-telemetry.langfuse")
public interface LangfuseConfig {
    /**
     * The key for the base url
     */
    String BASE_URL_KEY = "quarkus.ai-telemetry.langfuse.base-url";

    /**
     * The key for the publicKey
     */
    String PUBLIC_KEY = "quarkus.ai-telemetry.langfuse.public-key";

    /**
     * The key for the secretKey
     */
    String SECRET_KEY = "quarkus.ai-telemetry.langfuse.secret-key";

    /**
     * The base URL of the Langfuse server. In dev and test modes, a nonempty application value
     * skips Dev Services discovery and startup, even for a localhost URL or an unexpanded expression.
     * Supply both project keys with the URL. Keys alone do not skip Dev Services.
     */
    String baseUrl();

    /**
     * Langfuse project public key, used for API authentication.
     * Found in the Langfuse dashboard under Settings &gt; API Keys.
     */
    String publicKey();

    /**
     * Langfuse project secret key, used for API authentication.
     * Found in the Langfuse dashboard under Settings &gt; API Keys.
     */
    String secretKey();

    /**
     * Timeout for Langfuse calls
     */
    @WithDefault("1m")
    Duration timeout();

    /**
     * Whether the Langfuse client should log requests
     */
    @WithDefault("false")
    Boolean logRequests();

    /**
     * Whether the Langfuse client should log responses
     */
    @WithDefault("false")
    Boolean logResponses();

    /**
     * Controls whether request/response bodies are pretty-printed if
     * {@link #logRequests()} or {@link #logResponses()} is set to {@code true}
     */
    @WithDefault("false")
    Boolean prettyPrint();

    /**
     * Timeout to establish a connection to Langfuse.
     * <p>
     * Defaults to {@code quarkus.ai-telemetry.langfuse.timeout}
     * </p>
     */
    @WithDefault("${quarkus.ai-telemetry.langfuse.timeout}")
    Duration connectTimeout();

    /**
     * Timeout for receiving a response from the Langfuse.
     * <p>
     * Defaults to {@code quarkus.ai-telemetry.langfuse.timeout}
     * </p>
     */
    @WithDefault("${quarkus.ai-telemetry.langfuse.timeout}")
    Duration readTimeout();

    /**
     * The environment name that the dedicated Langfuse exporter adds to each span as
     * {@code langfuse.environment} before filtering when {@code export-target=ADDITIONAL_EXPORTER}.
     *
     * @return the environment name, defaulting to {@code default}
     */
    @WithDefault("default")
    String environment();

    /**
     * Provides the configuration related to OpenTelemetry for Langfuse integration.
     */
    LangfuseOtelConfig otel();

    /**
     * Provides the configuration for the higher-level Langfuse API operations.
     */
    LangfuseApiConfig api();
}
