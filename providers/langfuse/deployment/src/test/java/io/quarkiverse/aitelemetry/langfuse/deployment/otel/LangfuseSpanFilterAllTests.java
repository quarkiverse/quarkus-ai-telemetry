package io.quarkiverse.aitelemetry.langfuse.deployment.otel;

import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.TimeUnit;

import jakarta.inject.Inject;

import org.jboss.shrinkwrap.api.ShrinkWrap;
import org.jboss.shrinkwrap.api.spec.JavaArchive;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.sdk.trace.SpanProcessor;
import io.quarkiverse.aitelemetry.langfuse.config.LangfuseConfig;
import io.quarkiverse.aitelemetry.langfuse.deployment.WiremockAware;
import io.quarkus.arc.All;
import io.quarkus.test.QuarkusExtensionTest;

class LangfuseSpanFilterAllTests extends WiremockAware {
    private static final String SPAN_NAME = "langfuse-export-test-database";
    private static final String ENVIRONMENT = "span-filter-all-test";

    @RegisterExtension
    static final QuarkusExtensionTest extensionTest = new QuarkusExtensionTest()
            .setArchiveProducer(() -> ShrinkWrap.create(JavaArchive.class))
            .overrideConfigKey("quarkus.ai-telemetry.langfuse.devservices.enabled", "false")
            .overrideConfigKey("quarkus.otel.exporter.otlp.enabled", "false")
            .overrideConfigKey("quarkus.ai-telemetry.langfuse.otel.export-target", "ADDITIONAL_EXPORTER")
            .overrideConfigKey("quarkus.otel.traces.sampler", "always_on")
            .overrideRuntimeConfigKey(LangfuseConfig.BASE_URL_KEY, wiremockUrlForConfig())
            .overrideRuntimeConfigKey(LangfuseConfig.PUBLIC_KEY, "pk-lf-test")
            .overrideRuntimeConfigKey(LangfuseConfig.SECRET_KEY, "sk-lf-test")
            .overrideRuntimeConfigKey("quarkus.ai-telemetry.langfuse.otel.span-filter", "ALL")
            .overrideRuntimeConfigKey("quarkus.ai-telemetry.langfuse.environment", ENVIRONMENT);

    @Inject
    Tracer tracer;

    @Inject
    @All
    List<SpanProcessor> processors;

    @Test
    void exportsNonAiSpanWithConfiguredEnvironment() {
        resetRequests();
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
        assertThat(exports)
                .extracting(request -> new String(request.getBody(), StandardCharsets.ISO_8859_1))
                .anySatisfy(body -> assertThat(body)
                        .contains(SPAN_NAME, "langfuse.environment", ENVIRONMENT));
    }
}
