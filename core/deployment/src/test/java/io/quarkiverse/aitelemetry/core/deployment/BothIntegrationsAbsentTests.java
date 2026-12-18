package io.quarkiverse.aitelemetry.core.deployment;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;

import jakarta.inject.Inject;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkiverse.aitelemetry.core.config.AiTelemetryConfig;
import io.quarkiverse.aitelemetry.core.config.SpanFilterType;
import io.quarkiverse.aitelemetry.core.deployment.config.AiTelemetryBuildTimeConfig;
import io.quarkus.bootstrap.classloading.QuarkusClassLoader;
import io.quarkus.builder.BuildChainBuilder;
import io.quarkus.builder.item.SimpleBuildItem;
import io.quarkus.deployment.builditem.ConfigurationBuildItem;
import io.quarkus.test.QuarkusExtensionTest;

class BothIntegrationsAbsentTests extends BaseAiTelemetryTests {
    @RegisterExtension
    static final QuarkusExtensionTest extensionTest = withTracingConsumer(state -> assertThat(state)
            .isEmpty())
            .addBuildChainCustomizer(chain -> ExampleExporters.registerIneligibleExporters(chain))
            .addBuildChainCustomizer(BaseAiTelemetryTests::registerCaptureRequest)
            .addBuildChainCustomizer(chain -> registerCaptureConsumer(chain, 1, 0))
            .addBuildChainCustomizer(chain -> registerLangChain4jConsumer(chain, marker -> assertThat(marker)
                    .isEmpty()))
            .addBuildChainCustomizer(BothIntegrationsAbsentTests::registerBuildTimeConfigConsumer)
            .overrideRuntimeConfigKey("quarkus.ai-telemetry.otel.span-filter", "ALL")
            .setExcludedDependencies(Set.of(OPEN_TELEMETRY, OPEN_TELEMETRY_DEPLOYMENT, LANGCHAIN4J, LANGCHAIN4J_DEPLOYMENT));

    @Inject
    AiTelemetryConfig config;

    @Test
    void skipsCaptureWithoutEitherIntegration() {
        assertNoCaptureSource();
    }

    @Test
    void producesNeitherBuildItemWithoutTheExtensions() {
        assertThat(QuarkusClassLoader.isClassPresentAtRuntime("io.quarkiverse.langchain4j.RegisterAiService"))
                .isFalse();
    }

    @Test
    void readsTheSpanFilterAtRuntime() {
        assertThat(config.otel()
                .spanFilter())
                .isEqualTo(SpanFilterType.ALL);
    }

    private static void registerBuildTimeConfigConsumer(BuildChainBuilder chain) {
        chain.addBuildStep(context -> {
            var result = context.consume(ConfigurationBuildItem.class)
                    .getReadResult();
            assertThat(result.getBuildTimeMappings())
                    .anyMatch(mapping -> mapping.getType() == AiTelemetryBuildTimeConfig.class);
            assertThat(result.getAllBuildTimeValues())
                    .containsKeys("quarkus.ai-telemetry.devservices.enabled",
                            "quarkus.ai-telemetry.devservices.shared",
                            "quarkus.ai-telemetry.otel.enabled",
                            "quarkus.ai-telemetry.otel.export-target",
                            "quarkus.ai-telemetry.langchain4j.tracing.defaults-enabled");
            context.produce(new BuildTimeConfigConsumerBuildItem());
        })
                .consumes(ConfigurationBuildItem.class)
                .produces(BuildTimeConfigConsumerBuildItem.class)
                .build()
                .addFinal(BuildTimeConfigConsumerBuildItem.class);
    }

    private static final class BuildTimeConfigConsumerBuildItem extends SimpleBuildItem {
    }
}
