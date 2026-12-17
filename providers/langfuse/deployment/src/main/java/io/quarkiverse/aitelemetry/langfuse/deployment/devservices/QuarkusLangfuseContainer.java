package io.quarkiverse.aitelemetry.langfuse.deployment.devservices;

import java.util.Map;
import java.util.Objects;

import org.jboss.logging.Logger;

import io.quarkiverse.aitelemetry.langfuse.config.LangfuseConfig;
import io.quarkiverse.aitelemetry.langfuse.deployment.devservices.config.LangfuseDevServicesConfig;
import io.quarkiverse.aitelemetry.langfuse.testcontainers.LangfuseContainer;
import io.quarkiverse.aitelemetry.langfuse.testcontainers.config.LangfuseContainerConfig;
import io.quarkus.deployment.builditem.Startable;

public class QuarkusLangfuseContainer extends LangfuseContainer implements Startable {
    private static final Logger LOG = Logger.getLogger(QuarkusLangfuseContainer.class);

    /**
     * Configuration key for the UI endpoint used by the Langfuse dev service
     */
    public static final String CONFIG_LANGFUSE_UI = LangfuseDevServicesProcessor.FEATURE + ".langfuse.ui";

    /**
     * Configuration key for the port number used by the Langfuse dev service
     */
    public static final String CONFIG_LANGFUSE_PORT = LangfuseDevServicesProcessor.FEATURE + ".langfuse.port";

    /**
     * Configuration key for the host name used by the Langfuse dev service
     */
    public static final String CONFIG_LANGFUSE_HTTP_SERVER = LangfuseDevServicesProcessor.FEATURE + ".langfuse.host";

    /**
     * Configuration key for the email address used in the Langfuse UI.
     * This key is utilized to define or retrieve the email associated with the Langfuse
     * development service's user interface.
     */
    public static final String CONFIG_LANGFUSE_UI_EMAIL = LangfuseDevServicesProcessor.FEATURE + ".langfuse.ui.email";

    /**
     * Configuration key for setting the password of the Langfuse UI user.
     * This value is primarily used for authenticating against the Langfuse UI
     * when running the Langfuse dev services container.
     *
     * The password should be set in conjunction with the corresponding email
     * configuration key to enable secure user authentication in the Langfuse
     * dev services environment.
     */
    public static final String CONFIG_LANGFUSE_UI_PASSWORD = LangfuseDevServicesProcessor.FEATURE + ".langfuse.ui.password";

    /**
     * Configuration key for the API endpoint used by the Langfuse dev service
     */
    public static final String CONFIG_LANGFUSE_API_ENDPOINT = LangfuseDevServicesProcessor.FEATURE
            + ".langfuse.api.endpoint";

    public QuarkusLangfuseContainer(LangfuseDevServicesConfig config) {
        this(config.toLangfuseContainerConfig());
    }

    QuarkusLangfuseContainer(LangfuseContainerConfig config) {
        super(config);
    }

    @Override
    public String getConnectionInfo() {
        return getLangfuseUrl();
    }

    @Override
    public void close() {
        stop();
    }

    private static String buildApiEndpoint(String host, int port) {
        return "http://%s:%d".formatted(host, port);
    }

    static Map<String, String> getDashboardConfig(String host, int port) {
        return Map.of(CONFIG_LANGFUSE_UI, buildApiEndpoint(host, port));
    }

    public static Map<String, String> getExposedConfig(LangfuseDevServicesConfig config, String host, int port) {
        var apiEndpoint = buildApiEndpoint(host, port);

        return Map.of(
                CONFIG_LANGFUSE_UI, apiEndpoint,
                CONFIG_LANGFUSE_PORT, Objects.toString(port),
                CONFIG_LANGFUSE_HTTP_SERVER, host,
                CONFIG_LANGFUSE_API_ENDPOINT, apiEndpoint,
                CONFIG_LANGFUSE_UI_EMAIL, config.langfuse().initUserEmail(),
                CONFIG_LANGFUSE_UI_PASSWORD, config.langfuse().initUserPassword(),
                LangfuseConfig.BASE_URL_KEY, apiEndpoint,
                LangfuseConfig.PUBLIC_KEY, config.langfuse().publicKey(),
                LangfuseConfig.SECRET_KEY, config.langfuse().secretKey());
    }
}
