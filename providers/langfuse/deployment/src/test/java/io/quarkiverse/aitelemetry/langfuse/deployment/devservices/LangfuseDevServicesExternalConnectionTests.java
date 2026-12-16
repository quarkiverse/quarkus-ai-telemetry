package io.quarkiverse.aitelemetry.langfuse.deployment.devservices;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.inject.Inject;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkiverse.aitelemetry.langfuse.config.LangfuseConfig;
import io.quarkus.builder.item.SimpleBuildItem;
import io.quarkus.deployment.builditem.DevServicesResultBuildItem;
import io.quarkus.deployment.builditem.FeatureBuildItem;
import io.quarkus.test.QuarkusExtensionTest;

class LangfuseDevServicesExternalConnectionTests {
    @RegisterExtension
    static final QuarkusExtensionTest extensionTest = new QuarkusExtensionTest()
            .withEmptyApplication()
            .overrideConfigKey(LangfuseConfig.BASE_URL_KEY, "http://localhost:18080")
            .overrideConfigKey(LangfuseConfig.PUBLIC_KEY, "pk-lf-external")
            .overrideConfigKey(LangfuseConfig.SECRET_KEY, "sk-lf-external")
            .addBuildChainCustomizer(chain -> chain.addBuildStep(context -> {
                assertThat(context.consumeMulti(FeatureBuildItem.class))
                        .extracting(FeatureBuildItem::getName)
                        .containsOnlyOnce(LangfuseDevServicesProcessor.FEATURE);
                assertThat(context.consumeMulti(DevServicesResultBuildItem.class))
                        .filteredOn(result -> LangfuseDevServicesProcessor.FEATURE.equals(result.getName()))
                        .isEmpty();
                context.produce(new LangfuseDevServicesCheckedBuildItem());
            })
                    .consumes(FeatureBuildItem.class)
                    .consumes(DevServicesResultBuildItem.class)
                    .produces(LangfuseDevServicesCheckedBuildItem.class)
                    .build()
                    .addFinal(LangfuseDevServicesCheckedBuildItem.class));

    @Inject
    LangfuseConfig config;

    @Test
    void preservesTheApplicationConnection() {
        assertThat(config.baseUrl())
                .isEqualTo("http://localhost:18080");
        assertThat(config.publicKey())
                .isEqualTo("pk-lf-external");
        assertThat(config.secretKey())
                .isEqualTo("sk-lf-external");
    }

    private static final class LangfuseDevServicesCheckedBuildItem extends SimpleBuildItem {
    }
}
