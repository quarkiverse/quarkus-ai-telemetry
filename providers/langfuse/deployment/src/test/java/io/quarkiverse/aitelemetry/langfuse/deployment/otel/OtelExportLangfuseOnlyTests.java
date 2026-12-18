package io.quarkiverse.aitelemetry.langfuse.deployment.otel;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.inject.Inject;

import org.eclipse.microprofile.config.ConfigProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.BeforeParameterizedClassInvocation;
import org.junit.jupiter.params.provider.CsvSource;

import io.opentelemetry.api.trace.Tracer;

@CsvSource({
        "default-exporter/unset, unset, unset",
        "additional-exporter/default-exporter, unset, unset",
        "DEFAULT_EXPORTER, unset, unset",
        "DEFAULT_EXPORTER, true, unset",
        "DEFAULT_EXPORTER, false, true"
})
class OtelExportLangfuseOnlyTests extends BaseOtelExportTests {
    @Inject
    Tracer tracer;

    @Test
    void inheritsConversationIdUnlessAlreadyPresent() {
        assertConversationIdPropagation(tracer);
    }

    @BeforeParameterizedClassInvocation
    static void verifyCaptureRegistrations() {
        expectCaptureRegistrations(1, 1);
    }

    @Test
    void configuresStandardExporterWithoutAdditionalProcessor() {
        assertThat(ConfigProvider.getConfig()
                .getValue("quarkus.otel.exporter.otlp.endpoint", String.class))
                .isEqualTo("http://localhost:3000/api/public/otel");
        var config = ConfigProvider.getConfig();
        assertThat(config.getValue("quarkus.otel.exporter.otlp.headers", String.class))
                .isEqualTo("Authorization=Basic cGstbGYtdGVzdDpzay1sZi10ZXN0");
        assertThat(config.getValue("quarkus.otel.exporter.otlp.traces.protocol", String.class))
                .isEqualTo("http/protobuf");
        assertThat(config.getConfigSources())
                .filteredOn(source -> source.getName().contains("LangfuseOtelConfigSource"))
                .singleElement()
                .satisfies(source -> assertThat(source.getOrdinal()).isEqualTo(50));
        assertThat(hasAdditionalProcessor())
                .isFalse();
    }

    @Test
    void suppliesLangChain4jCaptureDefaults() {
        assertCaptureDefaults(true);
    }
}
