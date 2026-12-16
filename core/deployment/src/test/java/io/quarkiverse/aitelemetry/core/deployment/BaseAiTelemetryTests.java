package io.quarkiverse.aitelemetry.core.deployment;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

import io.quarkus.builder.BuildChainBuilder;
import io.quarkus.builder.ConsumeFlag;
import io.quarkus.builder.ConsumeFlags;
import io.quarkus.builder.item.SimpleBuildItem;
import io.quarkus.deployment.BooleanSupplierFactoryBuildItem;
import io.quarkus.deployment.dev.devservices.DevServicesConfig;
import io.quarkus.maven.dependency.ArtifactKey;
import io.quarkus.test.QuarkusExtensionTest;

abstract class BaseAiTelemetryTests {
    static final ArtifactKey OPEN_TELEMETRY = ArtifactKey.of("io.quarkus", "quarkus-opentelemetry");
    static final ArtifactKey OPEN_TELEMETRY_DEPLOYMENT = ArtifactKey.of("io.quarkus", "quarkus-opentelemetry-deployment");
    static final ArtifactKey LANGCHAIN4J = ArtifactKey.of("io.quarkiverse.langchain4j", "quarkus-langchain4j-core");
    static final ArtifactKey LANGCHAIN4J_DEPLOYMENT = ArtifactKey.of("io.quarkiverse.langchain4j",
            "quarkus-langchain4j-core-deployment");

    static QuarkusExtensionTest withOpenTelemetry(Consumer<Optional<Boolean>> assertion) {
        return withTracingConsumer(assertion)
                .overrideConfigKey("quarkus.otel.exporter.otlp.enabled", "false");
    }

    static QuarkusExtensionTest withTracingConsumer(Consumer<Optional<Boolean>> assertion) {
        return new QuarkusExtensionTest()
                .withEmptyApplication()
                .addBuildChainCustomizer(chain -> registerTracingConsumer(chain, new FirstConsumerBuildItem(), assertion));
    }

    static void registerSecondTracingConsumer(BuildChainBuilder chain, Consumer<Optional<Boolean>> assertion) {
        registerTracingConsumer(chain, new SecondConsumerBuildItem(), assertion);
    }

    private static void registerTracingConsumer(BuildChainBuilder chain, SimpleBuildItem output,
            Consumer<Optional<Boolean>> assertion) {
        chain.addBuildStep(context -> {
            var tracingState = Optional.ofNullable(context.consume(OpenTelemetryAvailableBuildItem.class))
                    .map(OpenTelemetryAvailableBuildItem::isTracingEnabled);
            assertion.accept(tracingState);
            context.produce(output);
        })
                .consumes(OpenTelemetryAvailableBuildItem.class, ConsumeFlags.of(ConsumeFlag.OPTIONAL))
                .produces(output.getClass())
                .build()
                .addFinal(output.getClass());
    }

    static void registerLangChain4jConsumer(BuildChainBuilder chain,
            Consumer<Optional<LangChain4jAvailableBuildItem>> assertion) {
        chain.addBuildStep(context -> {
            var marker = Optional.ofNullable(context.consume(LangChain4jAvailableBuildItem.class));
            assertion.accept(marker);
            context.produce(new LangChain4jConsumerBuildItem());
        })
                .consumes(LangChain4jAvailableBuildItem.class, ConsumeFlags.of(ConsumeFlag.OPTIONAL))
                .produces(LangChain4jConsumerBuildItem.class)
                .build()
                .addFinal(LangChain4jConsumerBuildItem.class);
    }

    static QuarkusExtensionTest withDevServicesConsumer(Consumer<Boolean> assertion) {
        return new QuarkusExtensionTest()
                .withEmptyApplication()
                .overrideConfigKey("quarkus.otel.exporter.otlp.enabled", "false")
                .addBuildChainCustomizer(chain -> registerDevServicesConsumer(chain, assertion));
    }

    private static void registerDevServicesConsumer(BuildChainBuilder chain, Consumer<Boolean> assertion) {
        chain.addBuildStep(context -> {
            var provider = ExampleProvider.createBuildTimeConfig(Map.of(
                    "quarkus.ai-telemetry.devservices.enabled", "false",
                    "quarkus.ai-telemetry.example.devservices.enabled", "true"));
            var isProviderEnabled = provider.devservices()
                    .enabled();
            assertThat(isProviderEnabled)
                    .isTrue();

            var gate = context.consume(BooleanSupplierFactoryBuildItem.class)
                    .get(DevServicesConfig.Enabled.class);
            assertion.accept(gate.getAsBoolean() && isProviderEnabled);
            context.produce(new DevServicesConsumerBuildItem());
        })
                .consumes(BooleanSupplierFactoryBuildItem.class)
                .produces(DevServicesConsumerBuildItem.class)
                .build()
                .addFinal(DevServicesConsumerBuildItem.class);
    }

    private static final class DevServicesConsumerBuildItem extends SimpleBuildItem {
    }

    private static final class LangChain4jConsumerBuildItem extends SimpleBuildItem {
    }

    private static final class FirstConsumerBuildItem extends SimpleBuildItem {
    }

    private static final class SecondConsumerBuildItem extends SimpleBuildItem {
    }
}
