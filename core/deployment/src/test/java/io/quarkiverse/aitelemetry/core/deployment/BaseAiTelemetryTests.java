package io.quarkiverse.aitelemetry.core.deployment;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

import org.eclipse.microprofile.config.ConfigProvider;
import org.eclipse.microprofile.config.spi.ConfigSource;
import org.jboss.shrinkwrap.api.asset.StringAsset;

import io.quarkiverse.aitelemetry.core.langchain4j.LangChain4jTracingConfigBuilder;
import io.quarkiverse.aitelemetry.core.langchain4j.LangChain4jTracingConfigSourceFactory;
import io.quarkus.builder.BuildChainBuilder;
import io.quarkus.builder.BuildContext;
import io.quarkus.builder.ConsumeFlag;
import io.quarkus.builder.ConsumeFlags;
import io.quarkus.builder.item.SimpleBuildItem;
import io.quarkus.deployment.BooleanSupplierFactoryBuildItem;
import io.quarkus.deployment.builditem.ConfigurationBuildItem;
import io.quarkus.deployment.builditem.RunTimeConfigBuilderBuildItem;
import io.quarkus.deployment.dev.devservices.DevServicesConfig;
import io.quarkus.maven.dependency.ArtifactKey;
import io.quarkus.test.QuarkusExtensionTest;
import io.smallrye.config.Config;

abstract class BaseAiTelemetryTests {
    static final ArtifactKey OPEN_TELEMETRY = ArtifactKey.of("io.quarkus", "quarkus-opentelemetry");
    static final ArtifactKey OPEN_TELEMETRY_DEPLOYMENT = ArtifactKey.of("io.quarkus", "quarkus-opentelemetry-deployment");
    static final ArtifactKey LANGCHAIN4J = ArtifactKey.of("io.quarkiverse.langchain4j", "quarkus-langchain4j-core");
    static final ArtifactKey LANGCHAIN4J_DEPLOYMENT = ArtifactKey.of("io.quarkiverse.langchain4j",
            "quarkus-langchain4j-core-deployment");
    static final List<String> CAPTURE_KEYS = List.of(
            LangChain4jTracingConfigSourceFactory.LC4J_TRACING_INCLUDE_PROMPT,
            LangChain4jTracingConfigSourceFactory.LC4J_TRACING_INCLUDE_COMPLETION,
            LangChain4jTracingConfigSourceFactory.LC4J_TRACING_INCLUDE_TOOL_ARGUMENTS,
            LangChain4jTracingConfigSourceFactory.LC4J_TRACING_INCLUDE_TOOL_RESULT);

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

    static void registerCaptureRequest(BuildChainBuilder chain) {
        chain.addBuildStep(CaptureRequestProducer::produce)
                .produces(LangChain4jTracingDefaultsRequestBuildItem.class)
                .build();
    }

    static void registerExampleProvider(BuildChainBuilder chain, boolean isProviderEnabled) {
        chain.addBuildStep(context -> {
            var globalPreference = context.consume(ConfigurationBuildItem.class)
                    .getReadResult()
                    .getAllBuildTimeValues()
                    .get("quarkus.ai-telemetry.otel.enabled")
                    .getValue();
            var provider = ExampleProvider.createBuildTimeConfig(Map.of(
                    "quarkus.ai-telemetry.otel.enabled", globalPreference,
                    "quarkus.ai-telemetry.example.otel.enabled", Boolean.toString(isProviderEnabled)));
            var isTracingEnabled = provider.otel()
                    .enabled();
            if (isTracingEnabled) {
                CaptureRequestProducer.produce(context);
            }
        })
                .consumes(ConfigurationBuildItem.class)
                .produces(LangChain4jTracingDefaultsRequestBuildItem.class)
                .build();
    }

    static void registerCaptureConsumer(BuildChainBuilder chain, int expectedRequests, int expectedBuilders) {
        chain.addBuildStep(context -> {
            assertThat(context.consumeMulti(LangChain4jTracingDefaultsRequestBuildItem.class))
                    .hasSize(expectedRequests);
            assertThat(context.consumeMulti(RunTimeConfigBuilderBuildItem.class))
                    .extracting(RunTimeConfigBuilderBuildItem::getBuilderClassName)
                    .filteredOn(LangChain4jTracingConfigBuilder.class.getName()::equals)
                    .hasSize(expectedBuilders);
            context.produce(new CaptureConsumerBuildItem());
        })
                .consumes(LangChain4jTracingDefaultsRequestBuildItem.class)
                .consumes(RunTimeConfigBuilderBuildItem.class)
                .produces(CaptureConsumerBuildItem.class)
                .build()
                .addFinal(CaptureConsumerBuildItem.class);
    }

    static void assertNoCaptureSource() {
        assertThat(ConfigProvider.getConfig()
                .getConfigSources())
                .noneMatch(BaseAiTelemetryTests::isCaptureSource);
    }

    static void assertSingleCaptureSource() {
        assertThat(ConfigProvider.getConfig()
                .getConfigSources())
                .filteredOn(BaseAiTelemetryTests::isCaptureSource)
                .extracting(ConfigSource::getOrdinal)
                .containsExactly(50);
    }

    private static boolean isCaptureSource(ConfigSource source) {
        return source.getName()
                .contains(LangChain4jTracingConfigSourceFactory.CONFIG_SOURCE_NAME);
    }

    static void assertCaptureDefaults() {
        assertSingleCaptureSource();
        var config = ConfigProvider.getConfig();
        assertThat(CAPTURE_KEYS)
                .allSatisfy(key -> assertThat(config.getValue(key, Boolean.class))
                        .as(key)
                        .isTrue());
    }

    static QuarkusExtensionTest withDevServicesConsumer(Consumer<Boolean> assertion) {
        return new QuarkusExtensionTest()
                .withApplicationRoot(archive -> archive.addAsManifestResource(
                        new StringAsset(ExampleProvider.BuildTimeConfig.class.getName()), "quarkus-config-roots.list"))
                .setAllowTestClassOutsideDeployment(true)
                .overrideConfigKey("quarkus.otel.exporter.otlp.enabled", "false")
                .overrideConfigKey("quarkus.ai-telemetry.devservices.enabled", "false")
                .overrideConfigKey("quarkus.ai-telemetry.example.devservices.enabled", "true")
                .overrideConfigKey("quarkus.ai-telemetry.devservices.shared", "false")
                .addBuildChainCustomizer(chain -> registerDevServicesConsumer(chain, assertion));
    }

    private static void registerDevServicesConsumer(BuildChainBuilder chain, Consumer<Boolean> assertion) {
        chain.addBuildStep(context -> {
            var services = Config.get()
                    .getConfigMapping(ExampleProvider.BuildTimeConfig.class)
                    .devservices();
            assertThat(services.enabled())
                    .isTrue();
            assertThat(services.shared())
                    .isFalse();

            var gate = context.consume(BooleanSupplierFactoryBuildItem.class)
                    .get(DevServicesConfig.Enabled.class);
            var canDiscover = gate.getAsBoolean() && (DevServicesActivation.evaluate(services,
                    ExampleProvider.BASE_URL_KEY, () -> true) == DevServicesActivation.START_DISCOVERY);
            assertion.accept(canDiscover);
            context.produce(new DevServicesConsumerBuildItem());
        })
                .consumes(BooleanSupplierFactoryBuildItem.class)
                .produces(DevServicesConsumerBuildItem.class)
                .build()
                .addFinal(DevServicesConsumerBuildItem.class);
    }

    // Keep construction of deployment build items out of the runtime test class loader.
    private static final class CaptureRequestProducer {
        static void produce(BuildContext context) {
            context.produce(new LangChain4jTracingDefaultsRequestBuildItem());
        }
    }

    private static final class CaptureConsumerBuildItem extends SimpleBuildItem {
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
