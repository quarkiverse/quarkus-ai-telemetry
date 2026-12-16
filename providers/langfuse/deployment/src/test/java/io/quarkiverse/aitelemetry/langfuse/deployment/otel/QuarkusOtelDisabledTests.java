package io.quarkiverse.aitelemetry.langfuse.deployment.otel;

import org.junit.jupiter.params.BeforeParameterizedClassInvocation;
import org.junit.jupiter.params.provider.CsvSource;

@CsvSource({
        "ALL, false, true",
        "LANGFUSE_ONLY, false, true"
})
class QuarkusOtelDisabledTests extends BaseOtelDisabledTests {
    @BeforeParameterizedClassInvocation
    static void disableQuarkusOpenTelemetry() {
        extensionTest.overrideConfigKey("quarkus.otel.enabled", "false");
    }
}
