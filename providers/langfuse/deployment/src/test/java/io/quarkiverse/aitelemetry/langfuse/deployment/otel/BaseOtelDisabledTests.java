package io.quarkiverse.aitelemetry.langfuse.deployment.otel;

import static org.assertj.core.api.Assertions.assertThat;

import org.eclipse.microprofile.config.ConfigProvider;
import org.eclipse.microprofile.config.spi.ConfigSource;
import org.junit.jupiter.api.Test;

import io.quarkiverse.aitelemetry.langfuse.otel.LangfuseOtelConfigSourceFactory;

abstract class BaseOtelDisabledTests extends BaseOtelExportTests {
    @Test
    void skipsBothLangfuseExportRoutes() {
        var config = ConfigProvider.getConfig();
        assertThat(spanProcessorInstance.isUnsatisfied())
                .isTrue();
        assertThat(config.getConfigSources())
                .extracting(ConfigSource::getName)
                .noneMatch(name -> name.contains(LangfuseOtelConfigSourceFactory.CONFIG_SOURCE_NAME));
        assertThat(config.getOptionalValue(LangfuseOtelConfigSourceFactory.OTEL_ENDPOINT_KEY, String.class)
                .filter(endpoint -> endpoint.contains("/api/public/otel")))
                .isEmpty();
    }

    @Test
    void skipsLangChain4jCaptureDefaults() {
        assertCaptureDefaults(false);
    }
}
