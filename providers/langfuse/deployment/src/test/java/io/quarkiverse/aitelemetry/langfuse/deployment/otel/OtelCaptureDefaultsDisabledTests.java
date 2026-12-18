package io.quarkiverse.aitelemetry.langfuse.deployment.otel;

import static org.assertj.core.api.Assertions.assertThat;

import org.eclipse.microprofile.config.ConfigProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.BeforeParameterizedClassInvocation;
import org.junit.jupiter.params.provider.CsvSource;

import io.quarkiverse.aitelemetry.core.langchain4j.LangChain4jTracingConfigSourceFactory;

@CsvSource({
        "ADDITIONAL_EXPORTER, unset, unset",
        "DEFAULT_EXPORTER, unset, unset"
})
class OtelCaptureDefaultsDisabledTests extends BaseOtelExportTests {
    private static final String APPLICATION_ENDPOINT = "http://localhost:14317";

    @BeforeParameterizedClassInvocation
    static void disableAutomaticCaptureDefaults(String exportTarget) {
        expectCaptureRegistrations(1, 0);
        extensionTest.overrideConfigKey("quarkus.ai-telemetry.langchain4j.tracing.defaults-enabled", "false")
                .overrideRuntimeConfigKey(LangChain4jTracingConfigSourceFactory.LC4J_TRACING_INCLUDE_PROMPT, "true");
        if (exportTarget.equals("ADDITIONAL_EXPORTER")) {
            extensionTest.overrideRuntimeConfigKey("quarkus.otel.exporter.otlp.endpoint", APPLICATION_ENDPOINT);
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
        var endpoint = config.getValue("quarkus.otel.exporter.otlp.endpoint", String.class);
        if (exportTarget.equals("ADDITIONAL_EXPORTER")) {
            assertThat(hasAdditionalProcessor())
                    .isTrue();
            assertThat(endpoint)
                    .isEqualTo(APPLICATION_ENDPOINT);
        } else {
            assertThat(hasAdditionalProcessor())
                    .isFalse();
            assertThat(endpoint)
                    .isEqualTo("http://localhost:3000/api/public/otel");
        }
    }
}
