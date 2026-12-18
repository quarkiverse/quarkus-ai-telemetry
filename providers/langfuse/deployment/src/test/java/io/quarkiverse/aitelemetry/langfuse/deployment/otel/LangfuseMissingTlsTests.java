package io.quarkiverse.aitelemetry.langfuse.deployment.otel;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkiverse.aitelemetry.langfuse.config.LangfuseConfig;
import io.quarkus.test.QuarkusExtensionTest;

class LangfuseMissingTlsTests {
    @RegisterExtension
    static final QuarkusExtensionTest extension = new QuarkusExtensionTest()
            .withEmptyApplication()
            .overrideConfigKey("quarkus.ai-telemetry.langfuse.devservices.enabled", "false")
            .overrideConfigKey("quarkus.otel.exporter.otlp.enabled", "false")
            .overrideRuntimeConfigKey(LangfuseConfig.BASE_URL_KEY, "https://example.invalid")
            .overrideRuntimeConfigKey(LangfuseConfig.PUBLIC_KEY, "pk-lf-test")
            .overrideRuntimeConfigKey(LangfuseConfig.SECRET_KEY, "sk-lf-test")
            .overrideRuntimeConfigKey("quarkus.ai-telemetry.langfuse.otel.tls-configuration-name", "missing-langfuse")
            .assertException(error -> assertThat(error)
                    .hasStackTraceContaining("missing-langfuse"));

    @Test
    void rejectsUnknownHttpsTrustConfigurationAtStartup() {
        throw new AssertionError("Unexpected startup");
    }
}
