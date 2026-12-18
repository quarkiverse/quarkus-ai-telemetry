package io.quarkiverse.aitelemetry.langfuse.deployment.otel;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkus.test.QuarkusExtensionTest;

class RejectLegacyLangfuseOnlyTests {
    @RegisterExtension
    static final QuarkusExtensionTest app = new QuarkusExtensionTest()
            .withEmptyApplication()
            .overrideConfigKey("quarkus.ai-telemetry.langfuse.devservices.enabled", "false")
            .overrideConfigKey("quarkus.ai-telemetry.langfuse.otel.export-target", "LANGFUSE_ONLY")
            .assertException(
                    error -> assertThat(error).hasStackTraceContaining("quarkus.ai-telemetry.langfuse.otel.export-target"));

    @Test
    void rejectsLegacyTarget() {
        throw new AssertionError("Unexpected startup");
    }
}
