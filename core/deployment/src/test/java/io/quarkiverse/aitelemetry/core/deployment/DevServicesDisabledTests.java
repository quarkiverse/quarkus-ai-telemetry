package io.quarkiverse.aitelemetry.core.deployment;

import static org.assertj.core.api.Assertions.assertThat;

import org.eclipse.microprofile.config.ConfigProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkus.test.QuarkusExtensionTest;

class DevServicesDisabledTests extends BaseAiTelemetryTests {
    @RegisterExtension
    static final QuarkusExtensionTest extensionTest = withDevServicesConsumer(canStart -> assertThat(canStart)
            .isFalse())
            .overrideConfigKey("quarkus.devservices.enabled", "false");

    @Test
    void blocksProviderOptInWhenQuarkusDisablesDevServices() {
        assertThat(ConfigProvider.getConfig()
                .getValue("quarkus.devservices.enabled", Boolean.class))
                .isFalse();
    }
}
