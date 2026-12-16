package io.quarkiverse.aitelemetry.langfuse.deployment.otel;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;

import org.eclipse.microprofile.config.ConfigProvider;
import org.eclipse.microprofile.config.spi.ConfigSource;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.BeforeParameterizedClassInvocation;
import org.junit.jupiter.params.Parameter;
import org.junit.jupiter.params.ParameterizedClass;

import io.quarkiverse.aitelemetry.langfuse.langchain4j.LangfuseLangchain4jConfigSourceFactory;
import io.quarkiverse.aitelemetry.langfuse.otel.LangfuseSpanProcessor;
import io.quarkus.test.QuarkusExtensionTest;

@ParameterizedClass(name = "target={0}, global={1}, langfuse={2}")
abstract class BaseOtelExportTests {
    @RegisterExtension
    static final QuarkusExtensionTest extensionTest = new QuarkusExtensionTest()
            .withEmptyApplication();

    @Parameter(0)
    String exportTarget;

    @Parameter(1)
    String globalEnabled;

    @Parameter(2)
    String langfuseEnabled;

    @Inject
    Instance<LangfuseSpanProcessor> spanProcessorInstance;

    @BeforeParameterizedClassInvocation
    static void configureLangfuseTracing(String exportTarget, String globalEnabled, String langfuseEnabled) {
        extensionTest.resetForParameterizedClass()
                .overrideConfigKey("quarkus.ai-telemetry.langfuse.devservices.enabled", "false")
                .overrideRuntimeConfigKey("quarkus.ai-telemetry.langfuse.base-url", "http://localhost:3000")
                .overrideRuntimeConfigKey("quarkus.ai-telemetry.langfuse.public-key", "pk-lf-test")
                .overrideRuntimeConfigKey("quarkus.ai-telemetry.langfuse.secret-key", "sk-lf-test");

        overrideIfSet("quarkus.ai-telemetry.langfuse.otel.export-target", exportTarget);
        overrideIfSet("quarkus.ai-telemetry.otel.enabled", globalEnabled);
        overrideIfSet("quarkus.ai-telemetry.langfuse.otel.enabled", langfuseEnabled);
    }

    private static void overrideIfSet(String key, String value) {
        if (!value.equals("unset")) {
            extensionTest.overrideConfigKey(key, value);
        }
    }

    static void assertCaptureDefaults(boolean isCaptureEnabled) {
        var config = ConfigProvider.getConfig();
        assertThat(config.getConfigSources())
                .extracting(ConfigSource::getName)
                .filteredOn(name -> name.contains(LangfuseLangchain4jConfigSourceFactory.CONFIG_SOURCE_NAME))
                .hasSize(isCaptureEnabled ? 1 : 0);

        assertThat(List.of(
                LangfuseLangchain4jConfigSourceFactory.LC4J_TRACING_INCLUDE_PROMPT,
                LangfuseLangchain4jConfigSourceFactory.LC4J_TRACING_INCLUDE_COMPLETION,
                LangfuseLangchain4jConfigSourceFactory.LC4J_TRACING_INCLUDE_TOOL_ARGUMENTS,
                LangfuseLangchain4jConfigSourceFactory.LC4J_TRACING_INCLUDE_TOOL_RESULT))
                .allSatisfy(key -> assertThat(config.getValue(key, Boolean.class))
                        .as(key)
                        .isEqualTo(isCaptureEnabled));
    }
}
