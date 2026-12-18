package io.quarkiverse.aitelemetry.core.deployment;

import static org.assertj.core.api.Assertions.assertThat;

import org.eclipse.microprofile.config.ConfigProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkus.test.QuarkusExtensionTest;

class OpenTelemetryTracingDisabledTests extends BaseAiTelemetryTests {
    @RegisterExtension
    static final QuarkusExtensionTest extensionTest = withOpenTelemetry(state -> assertThat(state)
            .contains(false))
            .addBuildChainCustomizer(chain -> ExampleExporters.registerIneligibleExporters(chain))
            .addBuildChainCustomizer(BaseAiTelemetryTests::registerCaptureRequest)
            .addBuildChainCustomizer(chain -> registerCaptureConsumer(chain, 1, 0))
            .addBuildChainCustomizer(chain -> registerLangChain4jConsumer(chain, marker -> assertThat(marker)
                    .isPresent()))
            .overrideConfigKey("quarkus.ai-telemetry.otel.enabled", "true")
            .overrideConfigKey("quarkus.otel.traces.enabled", "false");

    @Test
    void skipsCaptureWhenTracingIsDisabled() {
        assertNoCaptureSource();
    }

    @Test
    void reportsTracingOffDespiteTheEnabledAiTelemetryPreference() {
        assertThat(ConfigProvider.getConfig()
                .getValue("quarkus.ai-telemetry.otel.enabled", Boolean.class))
                .isTrue();
        assertThat(ConfigProvider.getConfig()
                .getValue("quarkus.otel.traces.enabled", Boolean.class))
                .isFalse();
    }
}
