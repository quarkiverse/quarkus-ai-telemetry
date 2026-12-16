package io.quarkiverse.aitelemetry.core.deployment;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkus.test.QuarkusExtensionTest;

class DisabledProviderCaptureTests extends BaseAiTelemetryTests {
    @RegisterExtension
    static final QuarkusExtensionTest extensionTest = withOpenTelemetry(state -> assertThat(state)
            .contains(true))
            .addBuildChainCustomizer(BaseAiTelemetryTests::registerCaptureRequest)
            .overrideConfigKey("quarkus.ai-telemetry.otel.enabled", "true")
            .addBuildChainCustomizer(chain -> registerExampleProvider(chain, false))
            .addBuildChainCustomizer(chain -> registerCaptureConsumer(chain, 1, 1));

    @Test
    void keepsCaptureDefaultsForTheParticipatingProvider() {
        assertCaptureDefaults();
    }
}
