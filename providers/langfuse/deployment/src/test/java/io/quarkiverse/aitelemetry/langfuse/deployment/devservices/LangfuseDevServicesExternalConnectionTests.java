package io.quarkiverse.aitelemetry.langfuse.deployment.devservices;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.inject.Inject;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.BeforeParameterizedClassInvocation;
import org.junit.jupiter.params.Parameter;
import org.junit.jupiter.params.ParameterizedClass;
import org.junit.jupiter.params.provider.ValueSource;

import io.quarkiverse.aitelemetry.langfuse.config.LangfuseConfig;
import io.quarkus.builder.item.SimpleBuildItem;
import io.quarkus.deployment.builditem.FeatureBuildItem;
import io.quarkus.runtime.configuration.ConfigUtils;
import io.quarkus.test.QuarkusExtensionTest;

@ParameterizedClass(name = "profiled expression with explicit opt-in={0}")
@ValueSource(booleans = { false, true })
class LangfuseDevServicesExternalConnectionTests {
    private static final String URL = "http://127.0.0.1:18080";

    @RegisterExtension
    static final QuarkusExtensionTest extensionTest = new QuarkusExtensionTest()
            .withEmptyApplication();

    @Parameter
    boolean hasProfiledExpression;

    @BeforeParameterizedClassInvocation
    static void configureApplicationConnection(boolean hasProfiledExpression) {
        extensionTest.resetForParameterizedClass()
                .addBuildChainCustomizer(chain -> LangfuseDevServicesChecks.expectOwnedServices(chain, 0))
                .overrideConfigKey(LangfuseConfig.PUBLIC_KEY, "pk-lf-external")
                .overrideConfigKey(LangfuseConfig.SECRET_KEY, "sk-lf-external")
                .addBuildChainCustomizer(chain -> chain.addBuildStep(context -> {
                    assertThat(context.consumeMulti(FeatureBuildItem.class))
                            .extracting(FeatureBuildItem::getName)
                            .containsOnlyOnce(LangfuseDevServicesProcessor.FEATURE);
                    assertThat(ConfigUtils.isPropertyPresent("external.langfuse.url"))
                            .isFalse();
                    context.produce(new LangfuseFeatureCheckedBuildItem());
                })
                        .consumes(FeatureBuildItem.class)
                        .produces(LangfuseFeatureCheckedBuildItem.class)
                        .build()
                        .addFinal(LangfuseFeatureCheckedBuildItem.class));

        if (hasProfiledExpression) {
            extensionTest.overrideConfigKey("quarkus.ai-telemetry.langfuse.devservices.enabled", "true")
                    .overrideConfigKey("%test." + LangfuseConfig.BASE_URL_KEY, "${external.langfuse.url}")
                    .overrideRuntimeConfigKey("external.langfuse.url", URL);
        } else {
            extensionTest.overrideConfigKey(LangfuseConfig.BASE_URL_KEY, URL);
        }
    }

    @Inject
    LangfuseConfig config;

    @Test
    void preservesTheApplicationConnection() {
        assertThat(config.baseUrl())
                .isEqualTo(URL);
        assertThat(config.publicKey())
                .isEqualTo("pk-lf-external");
        assertThat(config.secretKey())
                .isEqualTo("sk-lf-external");
    }

    private static final class LangfuseFeatureCheckedBuildItem extends SimpleBuildItem {
    }
}
