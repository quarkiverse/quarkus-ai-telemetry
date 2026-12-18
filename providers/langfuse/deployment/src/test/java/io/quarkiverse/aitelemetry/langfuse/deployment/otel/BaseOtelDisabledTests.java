package io.quarkiverse.aitelemetry.langfuse.deployment.otel;

import static org.assertj.core.api.Assertions.assertThat;

import org.eclipse.microprofile.config.ConfigProvider;
import org.eclipse.microprofile.config.spi.ConfigSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.BeforeParameterizedClassInvocation;

abstract class BaseOtelDisabledTests extends BaseOtelExportTests {
    @BeforeParameterizedClassInvocation
    static void verifyCaptureRegistrations() {
        expectCaptureRegistrations(0, 0);
    }

    @Test
    void skipsBothLangfuseExportRoutes() {
        var config = ConfigProvider.getConfig();
        assertThat(hasAdditionalProcessor())
                .isFalse();
        assertThat(config.getConfigSources())
                .extracting(ConfigSource::getName)
                .noneMatch(name -> name.contains("LangfuseOtelConfigSource"));
        assertThat(config.getOptionalValue("quarkus.otel.exporter.otlp.endpoint", String.class)
                .filter(endpoint -> endpoint.contains("/api/public/otel")))
                .isEmpty();
    }

    @Test
    void skipsLangChain4jCaptureDefaults() {
        assertCaptureDefaults(false);
    }
}
