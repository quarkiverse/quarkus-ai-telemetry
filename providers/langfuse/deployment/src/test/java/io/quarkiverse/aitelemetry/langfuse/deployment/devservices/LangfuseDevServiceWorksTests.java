package io.quarkiverse.aitelemetry.langfuse.deployment.devservices;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;

import jakarta.inject.Inject;

import org.eclipse.microprofile.config.ConfigProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkiverse.aitelemetry.langfuse.api.LangfuseApi;
import io.quarkiverse.aitelemetry.langfuse.api.model.HealthResponse;
import io.quarkiverse.aitelemetry.langfuse.api.model.Project;
import io.quarkiverse.aitelemetry.langfuse.config.LangfuseConfig;
import io.quarkus.test.QuarkusExtensionTest;

class LangfuseDevServiceWorksTests {
    @RegisterExtension
    static final QuarkusExtensionTest extensionTest = new QuarkusExtensionTest()
            .withEmptyApplication()
            .addBuildChainCustomizer(chain -> LangfuseDevServicesChecks.expectOwnedServices(chain, 1))
            .overrideRuntimeConfigKey("quarkus.ai-telemetry.langfuse.log-requests", "true")
            .overrideRuntimeConfigKey("quarkus.ai-telemetry.langfuse.log-responses", "true");

    @Inject
    LangfuseApi langfuseApi;

    @Inject
    LangfuseConfig config;

    @Test
    void connectsToTheMappedWebPort() {
        var settings = ConfigProvider.getConfig();
        var host = settings.getValue(QuarkusLangfuseContainer.CONFIG_LANGFUSE_HTTP_SERVER, String.class);
        var port = settings.getValue(QuarkusLangfuseContainer.CONFIG_LANGFUSE_PORT, Integer.class);
        assertThat(config.baseUrl())
                .isEqualTo("http://%s:%d".formatted(host, port))
                .isEqualTo(settings.getValue(QuarkusLangfuseContainer.CONFIG_LANGFUSE_API_ENDPOINT, String.class));
    }

    @Test
    void exposesProjectKeysWithTheRequiredPrefixes() {
        assertThat(config.publicKey())
                .startsWith("pk-lf-");
        assertThat(config.secretKey())
                .startsWith("sk-lf-");
    }

    @Test
    void health() {
        assertThat(langfuseApi.health().healthHealth())
                .isNotNull()
                .extracting(HealthResponse::getStatus)
                .isEqualTo("OK");
    }

    @Test
    void healthAsync() {
        assertThat(langfuseApi.asyncHealth().healthHealth())
                .succeedsWithin(Duration.ofSeconds(5))
                .isNotNull()
                .extracting(HealthResponse::getStatus)
                .isEqualTo("OK");
    }

    @Test
    void authenticatesWithTheInitialProjectKeys() {
        var projects = langfuseApi.projects()
                .projectsGet();

        assertThat(projects.getData())
                .extracting(Project::getId)
                .containsExactly("quarkus-dev-project");
    }
}
