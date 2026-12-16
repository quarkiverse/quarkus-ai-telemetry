package io.quarkiverse.aitelemetry.langfuse.deployment.otel;

import org.junit.jupiter.params.provider.CsvSource;

@CsvSource({
        "ALL, false, unset",
        "LANGFUSE_ONLY, false, unset",
        "ALL, true, false",
        "LANGFUSE_ONLY, true, false",
        "ALL, unset, false",
        "LANGFUSE_ONLY, unset, false"
})
class LangfuseOtelDisabledTests extends BaseOtelDisabledTests {
}
