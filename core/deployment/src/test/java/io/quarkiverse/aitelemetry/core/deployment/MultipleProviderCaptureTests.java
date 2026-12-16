package io.quarkiverse.aitelemetry.core.deployment;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkus.test.QuarkusExtensionTest;

class MultipleProviderCaptureTests extends BaseAiTelemetryTests {
    @RegisterExtension
    static final QuarkusExtensionTest extensionTest = withOpenTelemetry(state -> assertThat(state)
            .contains(true))
            .addBuildChainCustomizer(BaseAiTelemetryTests::registerCaptureRequest)
            .addBuildChainCustomizer(BaseAiTelemetryTests::registerCaptureRequest)
            .addBuildChainCustomizer(chain -> registerCaptureConsumer(chain, 2, 1));

    @Test
    void suppliesOneCaptureSourceForTwoProviders() {
        assertCaptureDefaults();
    }
}
