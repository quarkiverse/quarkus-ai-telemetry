package io.quarkiverse.aitelemetry.core.deployment;

import static org.assertj.core.api.Assertions.assertThat;

import org.eclipse.microprofile.config.ConfigProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkus.test.QuarkusExtensionTest;

class OpenTelemetryDisabledTests extends BaseAiTelemetryTests {
    @RegisterExtension
    static final QuarkusExtensionTest extensionTest = withOpenTelemetry(state -> assertThat(state)
            .isEmpty())
            .addBuildChainCustomizer(chain -> ExampleExporters.registerIneligibleExporters(chain))
            .addBuildChainCustomizer(BaseAiTelemetryTests::registerCaptureRequest)
            .addBuildChainCustomizer(chain -> registerCaptureConsumer(chain, 1, 0))
            .addBuildChainCustomizer(chain -> registerLangChain4jConsumer(chain, marker -> assertThat(marker)
                    .isPresent()))
            .overrideConfigKey("quarkus.ai-telemetry.otel.enabled", "true")
            .overrideConfigKey("quarkus.otel.enabled", "false");

    @Test
    void skipsCaptureWhenOpenTelemetryIsDisabled() {
        assertNoCaptureSource();
    }

    @Test
    void detectsOnlyLangChain4jWhenQuarkusDisablesOpenTelemetry() {
        assertThat(ConfigProvider.getConfig()
                .getValue("quarkus.ai-telemetry.otel.enabled", Boolean.class))
                .isTrue();
        assertThat(ConfigProvider.getConfig()
                .getValue("quarkus.otel.enabled", Boolean.class))
                .isFalse();
    }
}
