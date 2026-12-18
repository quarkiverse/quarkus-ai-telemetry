package io.quarkiverse.aitelemetry.langfuse.deployment.otel;

import org.junit.jupiter.params.BeforeParameterizedClassInvocation;
import org.junit.jupiter.params.provider.CsvSource;

@CsvSource({
        "ADDITIONAL_EXPORTER, false, true",
        "DEFAULT_EXPORTER, false, true"
})
class QuarkusOtelDisabledTests extends BaseOtelDisabledTests {
    @BeforeParameterizedClassInvocation
    static void disableQuarkusOpenTelemetry() {
        extensionTest.overrideConfigKey("quarkus.otel.enabled", "false");
    }
}
