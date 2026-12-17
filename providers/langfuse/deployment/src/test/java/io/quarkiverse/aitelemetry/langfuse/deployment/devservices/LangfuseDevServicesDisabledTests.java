package io.quarkiverse.aitelemetry.langfuse.deployment.devservices;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.inject.Inject;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.BeforeParameterizedClassInvocation;
import org.junit.jupiter.params.Parameter;
import org.junit.jupiter.params.ParameterizedClass;
import org.junit.jupiter.params.provider.CsvSource;

import io.quarkiverse.aitelemetry.langfuse.config.LangfuseConfig;
import io.quarkus.test.QuarkusExtensionTest;

@ParameterizedClass(name = "framework={0}, global={1}, langfuse={2}")
@CsvSource({
        "false, true, true",
        "true, false, unset",
        "true, true, false"
})
class LangfuseDevServicesDisabledTests {
    @RegisterExtension
    static final QuarkusExtensionTest extensionTest = new QuarkusExtensionTest()
            .withEmptyApplication();

    @Parameter(0)
    String framework;

    @Parameter(1)
    String global;

    @Parameter(2)
    String provider;

    @Inject
    LangfuseConfig config;

    @BeforeParameterizedClassInvocation
    static void configureDevServices(String framework, String global, String provider) {
        extensionTest.resetForParameterizedClass()
                .overrideConfigKey("quarkus.devservices.enabled", framework)
                .overrideConfigKey("quarkus.ai-telemetry.devservices.enabled", global)
                .overrideRuntimeConfigKey(LangfuseConfig.BASE_URL_KEY, "http://localhost:18080")
                .overrideRuntimeConfigKey(LangfuseConfig.PUBLIC_KEY, "pk-lf-runtime")
                .overrideRuntimeConfigKey(LangfuseConfig.SECRET_KEY, "sk-lf-runtime")
                .addBuildChainCustomizer(chain -> LangfuseDevServicesChecks.expectOwnedServices(chain, 0));
        if (!provider.equals("unset")) {
            extensionTest.overrideConfigKey("quarkus.ai-telemetry.langfuse.devservices.enabled", provider);
        }
    }

    @Test
    void startsWithoutAServiceUsingRuntimeOnlySettings() {
        assertThat(config.baseUrl())
                .isEqualTo("http://localhost:18080");
    }
}
