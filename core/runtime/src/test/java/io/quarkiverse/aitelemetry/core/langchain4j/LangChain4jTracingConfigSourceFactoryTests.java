package io.quarkiverse.aitelemetry.core.langchain4j;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Test;

import io.smallrye.config.PropertiesConfigSource;
import io.smallrye.config.SmallRyeConfigBuilder;

class LangChain4jTracingConfigSourceFactoryTests {
    private static final Map<String, String> CAPTURE_DEFAULTS = Map.of(
            "quarkus.langchain4j.tracing.include-prompt", "true",
            "quarkus.langchain4j.tracing.include-completion", "true",
            "quarkus.langchain4j.tracing.include-tool-arguments", "true",
            "quarkus.langchain4j.tracing.include-tool-result", "true");

    @Test
    void preservesBuilderAndFactoryInitializationPriorities() {
        assertThat(new LangChain4jTracingConfigBuilder().priority())
                .isEqualTo(Integer.MIN_VALUE + 50);
        assertThat(new LangChain4jTracingConfigSourceFactory().getPriority())
                .hasValue(Integer.MIN_VALUE + 100);
    }

    @Test
    void registersOneSourceWithOnlyTheFourCaptureDefaults() {
        var config = new LangChain4jTracingConfigBuilder()
                .configBuilder(new SmallRyeConfigBuilder())
                .build();

        assertThat(config.getConfigSources(PropertiesConfigSource.class))
                .singleElement()
                .satisfies(source -> {
                    assertThat(source.getName())
                            .contains("LangChain4jTracingConfigSource");
                    assertThat(source.getOrdinal())
                            .isEqualTo(50);
                    assertThat(source.getProperties())
                            .containsExactlyInAnyOrderEntriesOf(CAPTURE_DEFAULTS);
                });
    }

    @Test
    void honorsEachCaptureOverrideIndependently() {
        for (var key : CAPTURE_DEFAULTS.keySet()) {
            var application = new PropertiesConfigSource(Map.of(key, "false"), "application", 250);
            var config = new LangChain4jTracingConfigBuilder()
                    .configBuilder(new SmallRyeConfigBuilder())
                    .withSources(application)
                    .build();

            assertThat(CAPTURE_DEFAULTS.keySet())
                    .allSatisfy(candidate -> assertThat(config.getValue(candidate, Boolean.class))
                            .as("%s when %s is disabled", candidate, key)
                            .isEqualTo(!candidate.equals(key)));
        }
    }
}
