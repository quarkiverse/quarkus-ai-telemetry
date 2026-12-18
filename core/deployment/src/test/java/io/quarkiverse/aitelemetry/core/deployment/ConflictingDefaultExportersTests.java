package io.quarkiverse.aitelemetry.core.deployment;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkus.test.QuarkusExtensionTest;

class ConflictingDefaultExportersTests extends BaseAiTelemetryTests {
    @RegisterExtension
    static final QuarkusExtensionTest extension = withOpenTelemetry(state -> assertThat(state)
            .contains(true))
            .addBuildChainCustomizer(chain -> ExampleExporters.registerDefault(chain, "east", true))
            .addBuildChainCustomizer(chain -> ExampleExporters.registerDefault(chain, "west", true))
            .assertException(failure -> assertThat(failure)
                    .hasStackTraceContaining("Multiple providers selected DEFAULT_EXPORTER: east, west"));

    @Test
    void failsAugmentationForTwoActiveDefaults() {
    }
}
