package io.quarkiverse.aitelemetry.langfuse.deployment.otel;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import jakarta.inject.Inject;

import org.eclipse.microprofile.config.ConfigProvider;
import org.eclipse.microprofile.config.spi.ConfigSource;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.BeforeParameterizedClassInvocation;
import org.junit.jupiter.params.Parameter;
import org.junit.jupiter.params.ParameterizedClass;

import io.opentelemetry.api.baggage.Baggage;
import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Context;
import io.opentelemetry.sdk.trace.ReadableSpan;
import io.opentelemetry.sdk.trace.SpanProcessor;
import io.quarkiverse.aitelemetry.core.deployment.LangChain4jTracingDefaultsRequestBuildItem;
import io.quarkiverse.aitelemetry.core.langchain4j.LangChain4jTracingConfigBuilder;
import io.quarkiverse.aitelemetry.core.langchain4j.LangChain4jTracingConfigSourceFactory;
import io.quarkus.arc.All;
import io.quarkus.builder.item.SimpleBuildItem;
import io.quarkus.deployment.builditem.RunTimeConfigBuilderBuildItem;
import io.quarkus.test.QuarkusExtensionTest;

@ParameterizedClass(name = "target={0}, global={1}, langfuse={2}")
abstract class BaseOtelExportTests {
    @RegisterExtension
    static final QuarkusExtensionTest extensionTest = new QuarkusExtensionTest()
            .withEmptyApplication();

    @Parameter(0)
    String exportTarget;

    @Parameter(1)
    String globalEnabled;

    @Parameter(2)
    String langfuseEnabled;

    @Inject
    @All
    List<SpanProcessor> processors;

    void assertConversationIdPropagation(Tracer tracer) {
        var key = AttributeKey.stringKey("gen_ai.conversation.id");
        var parent = Baggage.builder()
                .put(key.getKey(), "parent")
                .build()
                .storeInContext(Context.root());
        var inherited = tracer.spanBuilder("inherited")
                .setParent(parent)
                .startSpan();
        var explicit = tracer.spanBuilder("explicit")
                .setParent(parent)
                .setAttribute(key, "existing")
                .startSpan();
        try {
            assertThat(((ReadableSpan) inherited).getAttribute(key))
                    .isEqualTo("parent");
            assertThat(((ReadableSpan) explicit).getAttribute(key))
                    .isEqualTo("existing");
        } finally {
            explicit.end();
            inherited.end();
        }
    }

    boolean hasAdditionalProcessor() {
        return processors.stream()
                .anyMatch(SpanProcessor::isEndRequired);
    }

    @BeforeParameterizedClassInvocation
    static void configureLangfuseTracing(String exportTarget, String globalEnabled, String langfuseEnabled) {
        extensionTest.resetForParameterizedClass()
                .overrideConfigKey("quarkus.ai-telemetry.langfuse.devservices.enabled", "false")
                .overrideConfigKey("quarkus.otel.traces.sampler", "always_on")
                .overrideConfigKey("quarkus.otel.exporter.otlp.enabled", "false")
                .overrideRuntimeConfigKey("quarkus.ai-telemetry.langfuse.base-url", "http://localhost:3000")
                .overrideRuntimeConfigKey("quarkus.ai-telemetry.langfuse.public-key", "pk-lf-test")
                .overrideRuntimeConfigKey("quarkus.ai-telemetry.langfuse.secret-key", "sk-lf-test");

        if (!"unset".equals(exportTarget)) {
            var targets = exportTarget.split("/", 2);
            if (targets.length == 2) {
                overrideIfSet("quarkus.ai-telemetry.otel.export-target", targets[0]);
                overrideIfSet("quarkus.ai-telemetry.langfuse.otel.export-target", targets[1]);
            } else {
                overrideIfSet("quarkus.ai-telemetry.langfuse.otel.export-target", exportTarget);
            }
        }
        overrideIfSet("quarkus.ai-telemetry.otel.enabled", globalEnabled);
        overrideIfSet("quarkus.ai-telemetry.langfuse.otel.enabled", langfuseEnabled);
    }

    private static void overrideIfSet(String key, String value) {
        if (!value.equals("unset")) {
            extensionTest.overrideConfigKey(key, value);
        }
    }

    static void expectCaptureRegistrations(int expectedRequests, int expectedBuilders) {
        extensionTest.addBuildChainCustomizer(chain -> chain.addBuildStep(context -> {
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
                .addFinal(CaptureConsumerBuildItem.class));
    }

    static void assertCaptureSourceCount(int expectedSources) {
        assertThat(ConfigProvider.getConfig()
                .getConfigSources())
                .extracting(ConfigSource::getName)
                .noneMatch(name -> name.contains("LangfuseLangchain4jConfigSource"))
                .filteredOn(name -> name.contains(LangChain4jTracingConfigSourceFactory.CONFIG_SOURCE_NAME))
                .hasSize(expectedSources);
    }

    static void assertCaptureDefaults(boolean isCaptureEnabled) {
        assertCaptureSourceCount(isCaptureEnabled ? 1 : 0);
        var config = ConfigProvider.getConfig();
        assertThat(List.of(
                LangChain4jTracingConfigSourceFactory.LC4J_TRACING_INCLUDE_PROMPT,
                LangChain4jTracingConfigSourceFactory.LC4J_TRACING_INCLUDE_COMPLETION,
                LangChain4jTracingConfigSourceFactory.LC4J_TRACING_INCLUDE_TOOL_ARGUMENTS,
                LangChain4jTracingConfigSourceFactory.LC4J_TRACING_INCLUDE_TOOL_RESULT))
                .allSatisfy(key -> assertThat(config.getValue(key, Boolean.class))
                        .as(key)
                        .isEqualTo(isCaptureEnabled));
    }

    private static final class CaptureConsumerBuildItem extends SimpleBuildItem {
    }
}
