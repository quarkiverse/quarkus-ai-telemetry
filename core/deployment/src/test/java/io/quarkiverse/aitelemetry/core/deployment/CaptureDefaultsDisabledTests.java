package io.quarkiverse.aitelemetry.core.deployment;

import static io.quarkiverse.aitelemetry.core.langchain4j.LangChain4jTracingConfigSourceFactory.LC4J_TRACING_INCLUDE_COMPLETION;
import static io.quarkiverse.aitelemetry.core.langchain4j.LangChain4jTracingConfigSourceFactory.LC4J_TRACING_INCLUDE_PROMPT;
import static io.quarkiverse.aitelemetry.core.langchain4j.LangChain4jTracingConfigSourceFactory.LC4J_TRACING_INCLUDE_TOOL_ARGUMENTS;
import static io.quarkiverse.aitelemetry.core.langchain4j.LangChain4jTracingConfigSourceFactory.LC4J_TRACING_INCLUDE_TOOL_RESULT;
import static org.assertj.core.api.Assertions.assertThat;

import org.eclipse.microprofile.config.ConfigProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkus.test.QuarkusExtensionTest;

class CaptureDefaultsDisabledTests extends BaseAiTelemetryTests {
    @RegisterExtension
    static final QuarkusExtensionTest extensionTest = withOpenTelemetry(state -> assertThat(state)
            .contains(true))
            .addBuildChainCustomizer(BaseAiTelemetryTests::registerCaptureRequest)
            .addBuildChainCustomizer(BaseAiTelemetryTests::registerCaptureRequest)
            .addBuildChainCustomizer(chain -> registerCaptureConsumer(chain, 2, 0))
            .overrideConfigKey("quarkus.ai-telemetry.langchain4j.tracing.defaults-enabled", "false")
            .overrideRuntimeConfigKey(LC4J_TRACING_INCLUDE_PROMPT, "true")
            .overrideRuntimeConfigKey(LC4J_TRACING_INCLUDE_COMPLETION, "false");

    @Test
    void preservesExplicitValuesAndLangChain4jToolDefaultsDespiteTwoRequests() {
        assertNoCaptureSource();
        var config = ConfigProvider.getConfig();
        assertThat(config.getValue(LC4J_TRACING_INCLUDE_PROMPT, Boolean.class))
                .isTrue();
        assertThat(config.getValue(LC4J_TRACING_INCLUDE_COMPLETION, Boolean.class))
                .isFalse();
        assertThat(config.getValue(LC4J_TRACING_INCLUDE_TOOL_ARGUMENTS, Boolean.class))
                .isFalse();
        assertThat(config.getValue(LC4J_TRACING_INCLUDE_TOOL_RESULT, Boolean.class))
                .isFalse();
    }
}
