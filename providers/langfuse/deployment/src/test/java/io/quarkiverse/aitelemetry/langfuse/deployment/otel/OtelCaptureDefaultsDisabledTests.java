package io.quarkiverse.aitelemetry.langfuse.deployment.otel;

import static org.assertj.core.api.Assertions.assertThat;

import org.eclipse.microprofile.config.ConfigProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.BeforeParameterizedClassInvocation;
import org.junit.jupiter.params.provider.CsvSource;

import io.quarkiverse.aitelemetry.core.langchain4j.LangChain4jTracingConfigSourceFactory;
import io.quarkiverse.aitelemetry.langfuse.otel.LangfuseOtelConfigSourceFactory;

@CsvSource({
        "ALL, unset, unset",
        "LANGFUSE_ONLY, unset, unset"
})
class OtelCaptureDefaultsDisabledTests extends BaseOtelExportTests {
    private static final String APPLICATION_ENDPOINT = "http://localhost:14317";

    @BeforeParameterizedClassInvocation
    static void disableAutomaticCaptureDefaults(String exportTarget) {
        expectCaptureRegistrations(1, 0);
        extensionTest.overrideConfigKey("quarkus.ai-telemetry.langchain4j.tracing.defaults-enabled", "false")
                .overrideRuntimeConfigKey(LangChain4jTracingConfigSourceFactory.LC4J_TRACING_INCLUDE_PROMPT, "true");
        if (exportTarget.equals("ALL")) {
            extensionTest.overrideRuntimeConfigKey(LangfuseOtelConfigSourceFactory.OTEL_ENDPOINT_KEY, APPLICATION_ENDPOINT);
        }
    }

    @Test
    void preservesExplicitPromptCaptureWhenAutomaticDefaultsAreDisabled() {
        assertCaptureSourceCount(0);
        var config = ConfigProvider.getConfig();
        assertThat(config.getValue(LangChain4jTracingConfigSourceFactory.LC4J_TRACING_INCLUDE_PROMPT, Boolean.class))
                .isTrue();
    }

    @Test
    void preservesSelectedExportRoute() {
        var config = ConfigProvider.getConfig();
        var endpoint = config.getValue(LangfuseOtelConfigSourceFactory.OTEL_ENDPOINT_KEY, String.class);
        if (exportTarget.equals("ALL")) {
            assertThat(spanProcessorInstance.isResolvable())
                    .isTrue();
            assertThat(endpoint)
                    .isEqualTo(APPLICATION_ENDPOINT);
        } else {
            assertThat(spanProcessorInstance.isUnsatisfied())
                    .isTrue();
            assertThat(endpoint)
                    .isEqualTo("http://localhost:3000/api/public/otel");
        }
    }
}
