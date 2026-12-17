package io.quarkiverse.aitelemetry.langfuse.deployment.devservices;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.AutoClose;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkiverse.aitelemetry.langfuse.config.LangfuseConfig;
import io.quarkiverse.aitelemetry.langfuse.deployment.devservices.config.LangfuseDevServicesMappings;
import io.quarkiverse.aitelemetry.langfuse.testcontainers.LangfuseContainer;
import io.quarkus.devservices.common.Labels;
import io.quarkus.test.QuarkusDevModeTest;

class LangfuseDevServicesDiscoveredReloadTests extends BaseLangfuseDevServicesReloadTests {
    private static final String SERVICE = "langfuse-" + UUID.randomUUID();

    @RegisterExtension
    static final QuarkusDevModeTest dev = createDevApplication(SERVICE);

    @AutoClose
    static final LangfuseContainer server = new LangfuseContainer(LangfuseDevServicesMappings.fromProperties(Map.of())
            .langfuse()
            .toLangfuseContainerConfig())
            .withLabel(Labels.QUARKUS_DEV_SERVICE, SERVICE);

    @BeforeAll
    static void startLabeledServer() {
        server.start();
    }

    @Test
    void requiresApplicationCredentialsAfterDiscovery() throws Exception {
        var discovered = requestConnection(connections);
        assertThat(discovered.body())
                .startsWith("%s keysMatchSource=true serviceSettings=6 ".formatted(server.getLangfuseUrl()));
        assertHealthyProject();

        configureApplicationConnection(dev, server.getLangfuseUrl());
        assertApplicationConnection(server.getLangfuseUrl());
        assertHealthyProject();

        removeApplicationConnection(dev);
        assertThat(requestConnection(connections).body())
                .isEqualTo(discovered.body());

        dev.modifyResourceFile("application.properties",
                old -> old + "%dev.quarkus.ai-telemetry.langfuse.base-url=http://localhost:18080\n");
        var external = requestConnection(connections);
        assertThat(external.statusCode())
                .isEqualTo(500);
        assertThat(external.body())
                .contains(LangfuseConfig.PUBLIC_KEY, LangfuseConfig.SECRET_KEY);

        removeApplicationConnection(dev);
        assertThat(requestConnection(connections).body())
                .isEqualTo(discovered.body());
        assertHealthyProject();
        assertThat(server.isRunning())
                .isTrue();
    }
}
