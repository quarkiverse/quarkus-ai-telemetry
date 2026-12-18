package io.quarkiverse.aitelemetry.langfuse.deployment.otel;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.inject.Inject;

import org.eclipse.microprofile.config.ConfigProvider;
import org.eclipse.microprofile.config.spi.ConfigSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.BeforeParameterizedClassInvocation;
import org.junit.jupiter.params.provider.CsvSource;

import io.opentelemetry.api.trace.Tracer;

@CsvSource({
        "additional-exporter/unset, unset, unset",
        "default-exporter/additional-exporter, unset, unset",
        "unset, unset, unset",
        "ADDITIONAL_EXPORTER, unset, unset",
        "ADDITIONAL_EXPORTER, true, unset",
        "ADDITIONAL_EXPORTER, false, true"
})
class OtelExportAllTests extends BaseOtelExportTests {
    private static final String APPLICATION_ENDPOINT = "http://localhost:14317";

    @Inject
    Tracer tracer;

    @Test
    void inheritsConversationIdUnlessAlreadyPresent() {
        assertConversationIdPropagation(tracer);
    }

    @BeforeParameterizedClassInvocation
    static void configureApplicationExporterAndVerifyCaptureRegistrations() {
        expectCaptureRegistrations(1, 1);
        extensionTest.overrideRuntimeConfigKey("quarkus.otel.exporter.otlp.endpoint", APPLICATION_ENDPOINT);
    }

    @Test
    void registersAdditionalProcessorAlongsideApplicationExporter() {
        var config = ConfigProvider.getConfig();
        assertThat(hasAdditionalProcessor())
                .isTrue();
        assertThat(config.getValue("quarkus.otel.exporter.otlp.endpoint", String.class))
                .isEqualTo(APPLICATION_ENDPOINT);
        assertThat(config.getConfigSources())
                .extracting(ConfigSource::getName)
                .noneMatch(name -> name.contains("LangfuseOtelConfigSource"));
    }

    @Test
    void suppliesLangChain4jCaptureDefaults() {
        assertCaptureDefaults(true);
    }
}
