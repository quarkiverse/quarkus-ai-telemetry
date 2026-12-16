package io.quarkiverse.aitelemetry.core.deployment;

import static org.assertj.core.api.Assertions.assertThat;

import org.eclipse.microprofile.config.ConfigProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkus.test.QuarkusExtensionTest;

class DevServicesEnabledTests extends BaseAiTelemetryTests {
    @RegisterExtension
    static final QuarkusExtensionTest extensionTest = withDevServicesConsumer(canStart -> assertThat(canStart)
            .isTrue())
            .overrideConfigKey("quarkus.devservices.enabled", "true");

    @Test
    void permitsProviderOptInWhenQuarkusEnablesDevServices() {
        assertThat(ConfigProvider.getConfig()
                .getValue("quarkus.devservices.enabled", Boolean.class))
                .isTrue();
    }
}
