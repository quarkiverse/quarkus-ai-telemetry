package io.quarkiverse.aitelemetry.langfuse.deployment.otel;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.BeforeParameterizedClassInvocation;
import org.junit.jupiter.params.provider.CsvSource;

import io.opentelemetry.sdk.trace.SpanProcessor;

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
    void keepsBothProcessorsInactive() {
        assertThat(processors)
                .hasSize(2)
                .allSatisfy(processor -> assertThat(processor)
                        .returns(false, SpanProcessor::isStartRequired)
                        .returns(false, SpanProcessor::isEndRequired));
    }
}
