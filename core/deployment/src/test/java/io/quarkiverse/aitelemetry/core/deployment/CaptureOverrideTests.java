package io.quarkiverse.aitelemetry.core.deployment;

import static org.assertj.core.api.Assertions.assertThat;

import org.eclipse.microprofile.config.ConfigProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.BeforeParameterizedClassInvocation;
import org.junit.jupiter.params.Parameter;
import org.junit.jupiter.params.ParameterizedClass;
import org.junit.jupiter.params.provider.FieldSource;

import io.quarkus.test.QuarkusExtensionTest;

@ParameterizedClass
@FieldSource("CAPTURE_KEYS")
class CaptureOverrideTests extends BaseAiTelemetryTests {
    @RegisterExtension
    static final QuarkusExtensionTest extensionTest = new QuarkusExtensionTest()
            .withEmptyApplication();

    @Parameter
    String disabledKey;

    @BeforeParameterizedClassInvocation
    static void disableCaptureSetting(String key) {
        extensionTest.resetForParameterizedClass()
                .overrideConfigKey("quarkus.otel.exporter.otlp.enabled", "false")
                .addBuildChainCustomizer(BaseAiTelemetryTests::registerCaptureRequest)
                .addBuildChainCustomizer(chain -> registerCaptureConsumer(chain, 1, 1))
                .overrideRuntimeConfigKey(key, "false");
    }

    @Test
    void overridesOnlyTheSelectedCaptureSetting() {
        assertSingleCaptureSource();
        var config = ConfigProvider.getConfig();
        assertThat(CAPTURE_KEYS)
                .allSatisfy(key -> assertThat(config.getValue(key, Boolean.class))
                        .as(key)
                        .isEqualTo(!key.equals(disabledKey)));
    }
}
