package io.quarkiverse.aitelemetry.langfuse.deployment.otel;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.util.List;
import java.util.concurrent.TimeUnit;

import jakarta.inject.Inject;

import org.jboss.logmanager.Level;
import org.jboss.logmanager.formatters.PatternFormatter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.sdk.trace.SpanProcessor;
import io.quarkiverse.aitelemetry.langfuse.config.LangfuseConfig;
import io.quarkus.arc.All;
import io.quarkus.test.QuarkusExtensionTest;

class LangfuseSpanExportConnectionFailureTests {
    private static final String CATEGORY = "io.quarkiverse.aitelemetry.core.otel.transport";
    private static final String ORIGIN = closedLoopbackEndpoint();

    @RegisterExtension
    static final QuarkusExtensionTest extension = new QuarkusExtensionTest()
            .withEmptyApplication()
            .overrideConfigKey("quarkus.ai-telemetry.langfuse.devservices.enabled", "false")
            .overrideConfigKey("quarkus.otel.exporter.otlp.enabled", "false")
            .overrideConfigKey("quarkus.otel.traces.sampler", "always_on")
            .overrideConfigKey("quarkus.log.category.\"%s\".level".formatted(CATEGORY), "DEBUG")
            .overrideRuntimeConfigKey(LangfuseConfig.BASE_URL_KEY, ORIGIN)
            .overrideRuntimeConfigKey(LangfuseConfig.PUBLIC_KEY, "pk-lf-test")
            .overrideRuntimeConfigKey(LangfuseConfig.SECRET_KEY, "sk-lf-test")
            .overrideRuntimeConfigKey("quarkus.ai-telemetry.langfuse.otel.trace-ingestion-path", "v1/traces?key=secret-query")
            .overrideRuntimeConfigKey("quarkus.ai-telemetry.langfuse.otel.proxy-options.password", "secret-password")
            .setLogRecordPredicate(record -> CATEGORY.equals(record.getLoggerName()))
            .assertLogRecords(records -> {
                var formatter = new PatternFormatter("%s");
                assertThat(records)
                        .allSatisfy(record -> {
                            assertThat(record.getThrown())
                                    .isNull();
                            assertThat(formatter.format(record))
                                    .doesNotContain("secret", "pk-lf-test", "sk-lf-test", "cGstbGYtdGVzdDpzay1sZi10ZXN0");
                        })
                        .filteredOn(record -> record.getLevel().intValue() >= Level.WARN.intValue())
                        .singleElement()
                        .extracting(formatter::format)
                        .asString()
                        .contains("Failed to export 1 span(s) to langfuse at %s/v1/traces".formatted(ORIGIN),
                                "ConnectException");
            });

    @Inject
    Tracer tracer;

    @Inject
    @All
    List<SpanProcessor> processors;

    @Test
    void reportsTheFinalRefusedConnectionOnce() {
        tracer.spanBuilder("secret-operation")
                .setAttribute("gen_ai.operation.name", "chat")
                .startSpan()
                .end();
        assertThat(SpanProcessor.composite(processors)
                .forceFlush()
                .join(15, TimeUnit.SECONDS)
                .isDone())
                .isTrue();
    }

    private static String closedLoopbackEndpoint() {
        try (var socket = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))) {
            return "http://127.0.0.1:%d".formatted(socket.getLocalPort());
        } catch (IOException failure) {
            throw new UncheckedIOException(failure);
        }
    }
}
