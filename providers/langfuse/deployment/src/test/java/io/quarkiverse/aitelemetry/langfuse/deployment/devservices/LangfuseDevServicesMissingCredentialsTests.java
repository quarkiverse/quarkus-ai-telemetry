package io.quarkiverse.aitelemetry.langfuse.deployment.devservices;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.fail;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkiverse.aitelemetry.langfuse.config.LangfuseConfig;
import io.quarkus.test.QuarkusExtensionTest;

class LangfuseDevServicesMissingCredentialsTests {
    @RegisterExtension
    static final QuarkusExtensionTest extensionTest = new QuarkusExtensionTest()
            .withEmptyApplication()
            .overrideConfigKey(LangfuseConfig.BASE_URL_KEY, "http://localhost:18080")
            .addBuildChainCustomizer(chain -> LangfuseDevServicesChecks.expectOwnedServices(chain, 0))
            .assertException(failure -> assertThat(failure)
                    .hasMessageContaining("Configuration validation failed")
                    .hasMessageContaining(LangfuseConfig.PUBLIC_KEY + " is required")
                    .hasMessageContaining(LangfuseConfig.SECRET_KEY + " is required"));

    @Test
    void rejectsAnApplicationUrlWithoutProjectKeys() {
        fail("The application should fail configuration validation");
    }
}
