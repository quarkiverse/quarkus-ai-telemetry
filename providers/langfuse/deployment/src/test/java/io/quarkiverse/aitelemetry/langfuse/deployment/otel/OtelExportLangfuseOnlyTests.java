package io.quarkiverse.aitelemetry.langfuse.deployment.otel;

import static org.assertj.core.api.Assertions.assertThat;

import org.eclipse.microprofile.config.ConfigProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.BeforeParameterizedClassInvocation;
import org.junit.jupiter.params.provider.CsvSource;

import io.quarkiverse.aitelemetry.langfuse.otel.LangfuseOtelConfigSourceFactory;

@CsvSource({
        "LANGFUSE_ONLY, unset, unset",
        "LANGFUSE_ONLY, true, unset",
        "LANGFUSE_ONLY, false, true"
})
class OtelExportLangfuseOnlyTests extends BaseOtelExportTests {
    @BeforeParameterizedClassInvocation
    static void verifyCaptureRegistrations() {
        expectCaptureRegistrations(1, 1);
    }

    @Test
    void configuresStandardExporterWithoutLangfuseSpanProcessor() {
        assertThat(ConfigProvider.getConfig()
                .getValue(LangfuseOtelConfigSourceFactory.OTEL_ENDPOINT_KEY, String.class))
                .isEqualTo("http://localhost:3000/api/public/otel");
        assertThat(spanProcessorInstance.isUnsatisfied())
                .isTrue();
    }

    @Test
    void suppliesLangChain4jCaptureDefaults() {
        assertCaptureDefaults(true);
    }
}
