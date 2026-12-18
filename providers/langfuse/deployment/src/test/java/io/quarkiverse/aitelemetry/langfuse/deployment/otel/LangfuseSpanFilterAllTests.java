package io.quarkiverse.aitelemetry.langfuse.deployment.otel;

import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.TimeUnit;

import jakarta.inject.Inject;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.BeforeParameterizedClassInvocation;
import org.junit.jupiter.params.Parameter;
import org.junit.jupiter.params.ParameterizedClass;
import org.junit.jupiter.params.provider.CsvSource;

import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.sdk.trace.SpanProcessor;
import io.quarkiverse.aitelemetry.core.config.SpanFilterType;
import io.quarkiverse.aitelemetry.langfuse.config.LangfuseConfig;
import io.quarkiverse.aitelemetry.langfuse.deployment.WiremockAware;
import io.quarkus.arc.All;
import io.quarkus.test.QuarkusExtensionTest;

@ParameterizedClass(name = "global={0}, provider={1}, expected={2}")
@CsvSource({
        "unset, unset, AI_ONLY",
        "AI_ONLY, unset, AI_ONLY",
        "ALL, unset, ALL",
        "AI_ONLY, ALL, ALL",
        "ALL, AI_ONLY, AI_ONLY"
})
class LangfuseSpanFilterAllTests extends WiremockAware {
    @Parameter(0)
    String global;
    @Parameter(1)
    String provider;
    @Parameter(2)
    SpanFilterType expected;

    private static final String SPAN_NAME = "langfuse-export-test-database";
    private static final String ENVIRONMENT = "span-filter-all-test";

    @RegisterExtension
    static final QuarkusExtensionTest extensionTest = new QuarkusExtensionTest()
            .withEmptyApplication();

    @BeforeParameterizedClassInvocation
    static void configureFilterOverrides(String global, String provider, SpanFilterType expected) {
        extensionTest.resetForParameterizedClass()
                .overrideConfigKey("quarkus.ai-telemetry.langfuse.devservices.enabled", "false")
                .overrideConfigKey("quarkus.otel.exporter.otlp.enabled", "false")
                .overrideConfigKey("quarkus.ai-telemetry.langfuse.otel.export-target", "ADDITIONAL_EXPORTER")
                .overrideConfigKey("quarkus.otel.traces.sampler", "always_on")
                .overrideRuntimeConfigKey(LangfuseConfig.BASE_URL_KEY, wiremockUrlForConfig())
                .overrideRuntimeConfigKey(LangfuseConfig.PUBLIC_KEY, "pk-lf-test")
                .overrideRuntimeConfigKey(LangfuseConfig.SECRET_KEY, "sk-lf-test")
                .overrideRuntimeConfigKey("quarkus.ai-telemetry.langfuse.environment", ENVIRONMENT);
        if (!global.equals("unset")) {
            extensionTest.overrideRuntimeConfigKey("quarkus.ai-telemetry.otel.span-filter", global);
        }
        if (!provider.equals("unset")) {
            extensionTest.overrideRuntimeConfigKey("quarkus.ai-telemetry.langfuse.otel.span-filter", provider);
        }
    }

    @Inject
    LangfuseConfig config;

    @Inject
    Tracer tracer;

    @Inject
    @All
    List<SpanProcessor> processors;

    @Test
    void exportsOnlySpansAllowedByTheEffectiveFilter() {
        assertThat(config.otel()
                .spanFilter())
                .isEqualTo(expected);
        resetRequests();
        tracer.spanBuilder("probe-chat")
                .setNoParent()
                .setAttribute("gen_ai.operation.name", "chat")
                .startSpan()
                .end();
        this.tracer.spanBuilder(SPAN_NAME)
                .setNoParent()
                .startSpan()
                .end();

        var flush = SpanProcessor.composite(processors)
                .forceFlush()
                .join(10, TimeUnit.SECONDS);
        assertThat(flush.isSuccess())
                .isTrue();

        var exports = wiremock().find(postRequestedFor(urlPathEqualTo("/api/public/otel/v1/traces")));
        var bodies = exports.stream()
                .map(request -> new String(request.getBody(), StandardCharsets.ISO_8859_1))
                .toList();
        assertThat(bodies)
                .anySatisfy(body -> assertThat(body)
                        .contains("probe-chat", "langfuse.environment", ENVIRONMENT));
        if (expected == SpanFilterType.ALL) {
            assertThat(bodies)
                    .anyMatch(body -> body.contains(SPAN_NAME));
        } else {
            assertThat(bodies)
                    .noneMatch(body -> body.contains(SPAN_NAME));
        }
    }
}
