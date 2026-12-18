package io.quarkiverse.aitelemetry.langfuse.deployment.otel;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.inject.Inject;

import org.eclipse.microprofile.config.ConfigProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.BeforeParameterizedClassInvocation;
import org.junit.jupiter.params.provider.CsvSource;

import com.github.tomakehurst.wiremock.client.WireMock;

import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.sdk.trace.SpanProcessor;
import io.quarkiverse.aitelemetry.langfuse.config.LangfuseConfig;

@CsvSource("unset, unset, unset")
class OtelSdkDisabledTests extends BaseOtelExportTests {
    @BeforeParameterizedClassInvocation
    static void disableSdkAtRuntime() {
        expectCaptureRegistrations(1, 1);
        extensionTest.overrideRuntimeConfigKey("quarkus.otel.sdk.disabled", "true")
                .overrideRuntimeConfigKey(LangfuseConfig.BASE_URL_KEY, "http://localhost:${quarkus.wiremock.devservices.port}");
    }

    @Test
    void retainsLangChain4jCaptureDefaultsWhenSdkIsDisabledAtRuntime() {
        assertCaptureDefaults(true);
    }

    @Inject
    Tracer tracer;

    @Test
    void emitsNoRequestsWhenTheSdkIsDisabled() {
        var port = ConfigProvider.getConfig()
                .getValue("quarkus.wiremock.devservices.port", Integer.class);
        var receiver = new WireMock(port);
        receiver.resetRequests();
        tracer.spanBuilder("disabled-sdk")
                .setAttribute("gen_ai.operation.name", "chat")
                .startSpan()
                .end();
        assertThat(SpanProcessor.composite(processors)
                .forceFlush()
                .isSuccess())
                .isTrue();
        assertThat(receiver.getServeEvents())
                .isEmpty();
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
