package io.quarkiverse.aitelemetry.core.deployment;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkus.bootstrap.classloading.QuarkusClassLoader;
import io.quarkus.test.QuarkusExtensionTest;

class OpenTelemetryAbsentTests extends BaseAiTelemetryTests {
    @RegisterExtension
    static final QuarkusExtensionTest extensionTest = withTracingConsumer(state -> assertThat(state)
            .isEmpty())
            .addBuildChainCustomizer(chain -> ExampleExporters.registerIneligibleExporters(chain))
            .addBuildChainCustomizer(BaseAiTelemetryTests::registerCaptureRequest)
            .addBuildChainCustomizer(chain -> registerCaptureConsumer(chain, 1, 0))
            .addBuildChainCustomizer(chain -> registerLangChain4jConsumer(chain, marker -> assertThat(marker)
                    .isPresent()))
            .setExcludedDependencies(Set.of(OPEN_TELEMETRY, OPEN_TELEMETRY_DEPLOYMENT));

    @Test
    void skipsCaptureWithoutOpenTelemetry() {
        assertNoCaptureSource();
    }

    @Test
    void detectsLangChain4jWithOnlyTheStandaloneOpenTelemetryApi() {
        assertThat(QuarkusClassLoader.isClassPresentAtRuntime("io.opentelemetry.api.OpenTelemetry"))
                .isTrue();
    }
}
