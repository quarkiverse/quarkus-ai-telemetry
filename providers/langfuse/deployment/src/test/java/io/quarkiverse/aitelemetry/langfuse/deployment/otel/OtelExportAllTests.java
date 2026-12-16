package io.quarkiverse.aitelemetry.langfuse.deployment.otel;

import static org.assertj.core.api.Assertions.assertThat;

import org.eclipse.microprofile.config.ConfigProvider;
import org.eclipse.microprofile.config.spi.ConfigSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.BeforeParameterizedClassInvocation;
import org.junit.jupiter.params.provider.CsvSource;

import io.quarkiverse.aitelemetry.langfuse.otel.LangfuseOtelConfigSourceFactory;

@CsvSource({
        "unset, unset, unset",
        "ALL, unset, unset",
        "ALL, true, unset",
        "ALL, false, true"
})
class OtelExportAllTests extends BaseOtelExportTests {
    private static final String APPLICATION_ENDPOINT = "http://localhost:14317";

    @BeforeParameterizedClassInvocation
    static void configureApplicationExporterAndVerifyCaptureRegistrations() {
        expectCaptureRegistrations(1, 1);
        extensionTest.overrideRuntimeConfigKey(LangfuseOtelConfigSourceFactory.OTEL_ENDPOINT_KEY, APPLICATION_ENDPOINT);
    }

    @Test
    void registersLangfuseSpanProcessorAlongsideApplicationExporter() {
        var config = ConfigProvider.getConfig();
        assertThat(spanProcessorInstance.isResolvable())
                .isTrue();
        assertThat(config.getValue(LangfuseOtelConfigSourceFactory.OTEL_ENDPOINT_KEY, String.class))
                .isEqualTo(APPLICATION_ENDPOINT);
        assertThat(config.getConfigSources())
                .extracting(ConfigSource::getName)
                .noneMatch(name -> name.contains(LangfuseOtelConfigSourceFactory.CONFIG_SOURCE_NAME));
    }

    @Test
    void suppliesLangChain4jCaptureDefaults() {
        assertCaptureDefaults(true);
    }
}
