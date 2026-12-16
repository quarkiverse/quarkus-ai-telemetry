package io.quarkiverse.aitelemetry.langfuse.deployment.otel;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.BeforeParameterizedClassInvocation;
import org.junit.jupiter.params.provider.CsvSource;

@CsvSource("unset, unset, unset")
class OtelSdkDisabledTests extends BaseOtelExportTests {
    @BeforeParameterizedClassInvocation
    static void disableSdkAtRuntime() {
        expectCaptureRegistrations(1, 1);
        extensionTest.overrideRuntimeConfigKey("quarkus.otel.sdk.disabled", "true");
    }

    @Test
    void retainsLangChain4jCaptureDefaultsWhenSdkIsDisabledAtRuntime() {
        assertCaptureDefaults(true);
    }

    @Test
    void langfuseSpanProcessorIsNoop() {
        assertThat(spanProcessorInstance.isResolvable())
                .as("LangfuseSpanProcessor bean should be registered")
                .isTrue();

        assertThat(spanProcessorInstance.get()
                .isNoop())
                .as("LangfuseSpanProcessor should be a no-op when the OTel SDK is disabled")
                .isTrue();
    }
}
