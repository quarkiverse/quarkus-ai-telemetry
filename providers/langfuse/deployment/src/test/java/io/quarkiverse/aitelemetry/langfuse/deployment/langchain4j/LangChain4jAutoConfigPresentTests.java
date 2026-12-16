package io.quarkiverse.aitelemetry.langfuse.deployment.langchain4j;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.eclipse.microprofile.config.ConfigProvider;
import org.eclipse.microprofile.config.spi.ConfigSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.BeforeParameterizedClassInvocation;
import org.junit.jupiter.params.Parameter;
import org.junit.jupiter.params.ParameterizedClass;
import org.junit.jupiter.params.provider.FieldSource;

import io.quarkiverse.aitelemetry.core.langchain4j.LangChain4jTracingConfigSourceFactory;
import io.quarkus.test.QuarkusExtensionTest;

@ParameterizedClass
@FieldSource("CAPTURE_KEYS")
class LangChain4jAutoConfigPresentTests {
    static final List<String> CAPTURE_KEYS = List.of(
            LangChain4jTracingConfigSourceFactory.LC4J_TRACING_INCLUDE_PROMPT,
            LangChain4jTracingConfigSourceFactory.LC4J_TRACING_INCLUDE_COMPLETION,
            LangChain4jTracingConfigSourceFactory.LC4J_TRACING_INCLUDE_TOOL_ARGUMENTS,
            LangChain4jTracingConfigSourceFactory.LC4J_TRACING_INCLUDE_TOOL_RESULT);

    @RegisterExtension
    static final QuarkusExtensionTest extensionTest = new QuarkusExtensionTest()
            .withEmptyApplication();

    @Parameter
    String disabledKey;

    @BeforeParameterizedClassInvocation
    static void disableCaptureSetting(String key) {
        extensionTest.resetForParameterizedClass()
                .overrideConfigKey("quarkus.ai-telemetry.langfuse.devservices.enabled", "false")
                .overrideRuntimeConfigKey("quarkus.ai-telemetry.langfuse.base-url", "http://localhost:3000")
                .overrideRuntimeConfigKey("quarkus.ai-telemetry.langfuse.public-key", "pk-lf-test")
                .overrideRuntimeConfigKey("quarkus.ai-telemetry.langfuse.secret-key", "sk-lf-test")
                .overrideRuntimeConfigKey(key, "false");
    }

    @Test
    void overridesOnlyTheSelectedCaptureSetting() {
        var config = ConfigProvider.getConfig();
        assertThat(config.getConfigSources())
                .extracting(ConfigSource::getName)
                .filteredOn(name -> name.contains(LangChain4jTracingConfigSourceFactory.CONFIG_SOURCE_NAME))
                .hasSize(1);
        assertThat(CAPTURE_KEYS)
                .allSatisfy(key -> assertThat(config.getValue(key, Boolean.class))
                        .as(key)
                        .isEqualTo(!key.equals(disabledKey)));
    }
}
