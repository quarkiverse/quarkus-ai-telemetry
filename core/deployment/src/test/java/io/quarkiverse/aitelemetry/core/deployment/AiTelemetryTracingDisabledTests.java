package io.quarkiverse.aitelemetry.core.deployment;

import static org.assertj.core.api.Assertions.assertThat;

import org.eclipse.microprofile.config.ConfigProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkus.test.QuarkusExtensionTest;

class AiTelemetryTracingDisabledTests extends BaseAiTelemetryTests {
    @RegisterExtension
    static final QuarkusExtensionTest extensionTest = withOpenTelemetry(state -> assertThat(state)
            .contains(true))
            .addBuildChainCustomizer(chain -> registerExampleProvider(chain, true))
            .addBuildChainCustomizer(chain -> registerCaptureConsumer(chain, 1, 1))
            .overrideConfigKey("quarkus.otel.traces.enabled", "true")
            .overrideConfigKey("quarkus.ai-telemetry.otel.enabled", "false");

    @Test
    void suppliesCaptureDefaultsWhenAProviderOverridesTheGlobalPreference() {
        assertCaptureDefaults();
    }

    @Test
    void detectsQuarkusTracingWhenTheAiTelemetryPreferenceIsDisabled() {
        assertThat(ConfigProvider.getConfig()
                .getValue("quarkus.ai-telemetry.otel.enabled", Boolean.class))
                .isFalse();
    }
}
