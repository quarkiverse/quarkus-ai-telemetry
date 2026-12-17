package io.quarkiverse.aitelemetry.langfuse.deployment.devservices;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.inject.Inject;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.BeforeParameterizedClassInvocation;
import org.junit.jupiter.params.Parameter;
import org.junit.jupiter.params.ParameterizedClass;
import org.junit.jupiter.params.provider.CsvSource;

import io.quarkiverse.aitelemetry.langfuse.api.LangfuseApi;
import io.quarkiverse.aitelemetry.langfuse.api.model.Project;
import io.quarkiverse.aitelemetry.langfuse.config.LangfuseConfig;
import io.quarkus.test.QuarkusExtensionTest;

@ParameterizedClass(name = "public key={0}, secret key={1}")
@CsvSource({
        "true, false",
        "false, true",
        "true, true"
})
class LangfuseDevServicesProjectKeysTests {
    @RegisterExtension
    static final QuarkusExtensionTest extensionTest = new QuarkusExtensionTest()
            .withEmptyApplication();

    @Parameter(0)
    boolean hasPublicKey;

    @Parameter(1)
    boolean hasSecretKey;

    @Inject
    LangfuseApi api;

    @BeforeParameterizedClassInvocation
    static void configureProjectKeys(boolean hasPublicKey, boolean hasSecretKey) {
        extensionTest.resetForParameterizedClass()
                .addBuildChainCustomizer(chain -> LangfuseDevServicesChecks.expectOwnedServices(chain, 1));
        if (hasPublicKey) {
            extensionTest.overrideConfigKey(LangfuseConfig.PUBLIC_KEY, "pk-lf-quarkus");
        }
        if (hasSecretKey) {
            extensionTest.overrideConfigKey(LangfuseConfig.SECRET_KEY, "sk-lf-quarkus");
        }
    }

    @Test
    void authenticatesWithTheOwnedProjectWhenOnlyKeysAreConfigured() {
        assertThat(api.projects()
                .projectsGet()
                .getData())
                .extracting(Project::getId)
                .containsExactly("quarkus-dev-project");
    }
}
