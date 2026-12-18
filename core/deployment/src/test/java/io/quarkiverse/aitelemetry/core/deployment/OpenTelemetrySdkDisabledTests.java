package io.quarkiverse.aitelemetry.core.deployment;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import jakarta.inject.Inject;

import org.eclipse.microprofile.config.ConfigProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.opentelemetry.sdk.trace.SpanProcessor;
import io.quarkus.arc.All;
import io.quarkus.test.QuarkusExtensionTest;

class OpenTelemetrySdkDisabledTests extends BaseAiTelemetryTests {
    @RegisterExtension
    static final QuarkusExtensionTest extensionTest = new QuarkusExtensionTest()
            .withApplicationRoot(archive -> ExampleExporters.addProviderClasses(archive))
            .overrideConfigKey("quarkus.otel.exporter.otlp.enabled", "false")
            .addBuildChainCustomizer(chain -> ExampleExporters.registerAdditional(chain, "disabled", true))
            .addBuildChainCustomizer(chain -> registerCaptureConsumer(chain, 1, 1))
            .addBuildChainCustomizer(chain -> registerLangChain4jConsumer(chain, marker -> assertThat(marker)
                    .isPresent()))
            .overrideRuntimeConfigKey("quarkus.otel.sdk.disabled", "true");

    @Inject
    @All
    List<SpanProcessor> processors;

    @Test
    void leavesBothRegisteredProcessorsIdleWithoutDestinationSettings() {
        assertThat(processors)
                .hasSize(2)
                .allSatisfy(processor -> assertThat(processor)
                        .returns(false, SpanProcessor::isStartRequired)
                        .returns(false, SpanProcessor::isEndRequired));
    }

    @Test
    void suppliesCaptureDefaultsWhenTheSdkIsDisabledAtRuntime() {
        assertCaptureDefaults();
    }

    @Test
    void reportsBuildTimeTracingWhenSdkIsDisabledAtRuntime() {
        assertThat(ConfigProvider.getConfig()
                .getValue("quarkus.otel.sdk.disabled", Boolean.class))
                .isTrue();
    }
}
