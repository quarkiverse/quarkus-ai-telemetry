package io.quarkiverse.aitelemetry.langfuse.deployment.otel;

import static com.github.tomakehurst.wiremock.client.WireMock.ok;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

import jakarta.inject.Inject;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.BeforeParameterizedClassInvocation;
import org.junit.jupiter.params.Parameter;
import org.junit.jupiter.params.ParameterizedClass;
import org.junit.jupiter.params.provider.EnumSource;

import com.github.tomakehurst.wiremock.verification.LoggedRequest;

import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Context;
import io.opentelemetry.sdk.OpenTelemetrySdk;
import io.quarkiverse.aitelemetry.core.config.ExportTarget;
import io.quarkiverse.aitelemetry.langfuse.config.LangfuseConfig;
import io.quarkiverse.aitelemetry.langfuse.deployment.WiremockAware;
import io.quarkus.arc.ClientProxy;
import io.quarkus.test.QuarkusExtensionTest;

@ParameterizedClass
@EnumSource(ExportTarget.class)
class LangfuseOtlpDeliveryTests extends WiremockAware {
    private static final String DEDICATED = "/tenant/custom/traces";
    private static final String STANDARD = "/tenant/api/public/otel/v1/traces";
    private static final String APPLICATION = "/application/v1/traces";

    @RegisterExtension
    static final QuarkusExtensionTest extension = new QuarkusExtensionTest()
            .withEmptyApplication();

    @Parameter
    ExportTarget target;

    @Inject
    Tracer tracer;

    @Inject
    OpenTelemetry telemetry;

    @BeforeParameterizedClassInvocation
    static void configureReceivers(ExportTarget target) {
        extension.resetForParameterizedClass()
                .overrideConfigKey("quarkus.ai-telemetry.langfuse.devservices.enabled", "false")
                .overrideConfigKey("quarkus.ai-telemetry.langfuse.otel.export-target", target.name())
                .overrideConfigKey("quarkus.ai-telemetry.langchain4j.tracing.defaults-enabled", "false")
                .overrideConfigKey("quarkus.otel.traces.sampler", "always_on")
                .overrideConfigKey("quarkus.otel.metrics.enabled", "false")
                .overrideConfigKey("quarkus.otel.logs.enabled", "false")
                .overrideRuntimeConfigKey(LangfuseConfig.BASE_URL_KEY, wiremockUrlForConfig("/tenant/"))
                .overrideRuntimeConfigKey(LangfuseConfig.PUBLIC_KEY, "pk-lf-test")
                .overrideRuntimeConfigKey(LangfuseConfig.SECRET_KEY, "sk-lf-test")
                .overrideRuntimeConfigKey("quarkus.ai-telemetry.langfuse.otel.trace-ingestion-path", "/custom/traces")
                .overrideRuntimeConfigKey("quarkus.ai-telemetry.langfuse.otel.trace-ingestion-url", "https://unused.invalid")
                .overrideRuntimeConfigKey("quarkus.ai-telemetry.langfuse.otel.tls-configuration-name", "missing");
        if (target == ExportTarget.ADDITIONAL_EXPORTER) {
            extension.overrideRuntimeConfigKey("quarkus.otel.exporter.otlp.endpoint", wiremockUrlForConfig("/application"))
                    .overrideRuntimeConfigKey("quarkus.otel.exporter.otlp.headers", "X-Application=application");
        }
    }

    @Test
    void confinesHeadersAndEnrichmentToTheSelectedDestination() {
        resetRequests();
        for (var path : java.util.List.of(STANDARD, APPLICATION, DEDICATED)) {
            wiremock().register(post(urlPathEqualTo(path)).willReturn(ok()));
        }
        var parent = tracer.spanBuilder("example-parent")
                .setNoParent()
                .startSpan();
        var context = Context.root()
                .with(parent);
        tracer.spanBuilder("example-observation")
                .setParent(context)
                .setAttribute("langfuse.observation.type", "chain")
                .startSpan()
                .end();
        tracer.spanBuilder("example-sibling")
                .setParent(context)
                .startSpan()
                .end();
        parent.end();
        tracer.spanBuilder("example-conversation")
                .setNoParent()
                .setAttribute("gen_ai.conversation.id", "conversation")
                .startSpan()
                .end();
        tracer.spanBuilder("example-chat")
                .setNoParent()
                .setAttribute("gen_ai.input.messages", "  original message  ")
                .startSpan()
                .end();

        var sdk = (OpenTelemetrySdk) ClientProxy.unwrap(telemetry);
        assertThat(sdk.getSdkTracerProvider()
                .forceFlush()
                .join(15, TimeUnit.SECONDS)
                .isSuccess())
                .isTrue();

        var isAdditional = target == ExportTarget.ADDITIONAL_EXPORTER;
        var standard = singleExport(isAdditional ? APPLICATION : STANDARD);
        assertThat(body(standard))
                .contains("example-chat", "example-observation", "example-sibling", "example-parent", "example-conversation")
                .doesNotContain("langfuse.environment", "langfuse.trace.input");
        assertThat(standard.containsHeader("x-langfuse-ingestion-version"))
                .isFalse();
        if (isAdditional) {
            assertThat(standard.containsHeader("Authorization"))
                    .isFalse();
            assertThat(standard.getHeader("X-Application"))
                    .isEqualTo("application");
            var dedicated = singleExport(DEDICATED);
            assertLangfuseAuthorization(dedicated);
            assertThat(dedicated.getHeader("x-langfuse-ingestion-version"))
                    .isEqualTo("4");
            assertThat(body(dedicated))
                    .contains("example-parent", "example-observation", "example-chat", "langfuse.environment",
                            "langfuse.trace.input", "  original message  ")
                    .doesNotContain("example-conversation", "example-sibling");
        } else {
            assertLangfuseAuthorization(standard);
            assertThat(wiremock().find(postRequestedFor(urlPathEqualTo(DEDICATED))))
                    .isEmpty();
        }
    }

    private LoggedRequest singleExport(String path) {
        var requests = wiremock().find(postRequestedFor(urlPathEqualTo(path)));
        assertThat(requests)
                .hasSize(1);
        return requests.getFirst();
    }

    private static void assertLangfuseAuthorization(LoggedRequest request) {
        assertThat(request.getHeader("Authorization"))
                .isEqualTo("Basic cGstbGYtdGVzdDpzay1sZi10ZXN0");
        assertThat(request.containsHeader("X-Application"))
                .isFalse();
    }

    private static String body(LoggedRequest request) {
        return new String(request.getBody(), StandardCharsets.ISO_8859_1);
    }
}
