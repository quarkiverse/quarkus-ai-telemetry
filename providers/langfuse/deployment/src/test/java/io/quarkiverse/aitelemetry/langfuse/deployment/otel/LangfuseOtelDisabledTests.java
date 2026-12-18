package io.quarkiverse.aitelemetry.langfuse.deployment.otel;

import org.junit.jupiter.params.provider.CsvSource;

@CsvSource({
        "ADDITIONAL_EXPORTER, false, unset",
        "DEFAULT_EXPORTER, false, unset",
        "ADDITIONAL_EXPORTER, true, false",
        "DEFAULT_EXPORTER, true, false",
        "ADDITIONAL_EXPORTER, unset, false",
        "DEFAULT_EXPORTER, unset, false"
})
class LangfuseOtelDisabledTests extends BaseOtelDisabledTests {
}
