package io.quarkiverse.aitelemetry.langfuse.deployment.devservices.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class LangfuseDevServicesConfigTests {
    @ParameterizedTest
    @MethodSource("enablementSettings")
    void resolvesEnablementIndependentlyOfSharing(Map<String, String> properties, boolean expectedGlobal,
            boolean expectedLangfuse) {
        var mappings = LangfuseDevServicesMappings.fromProperties(properties);

        assertThat(mappings.global()
                .enabled())
                .isEqualTo(expectedGlobal);
        assertThat(mappings.global()
                .shared())
                .isTrue();
        assertThat(mappings.langfuse()
                .enabled())
                .isEqualTo(expectedLangfuse);
        assertThat(mappings.langfuse()
                .shared())
                .isTrue();
    }

    @ParameterizedTest
    @MethodSource("sharingSettings")
    void resolvesSharingIndependentlyOfEnablement(Map<String, String> properties, boolean expectedGlobal,
            boolean expectedLangfuse) {
        var mappings = LangfuseDevServicesMappings.fromProperties(properties);

        assertThat(mappings.global()
                .shared())
                .isEqualTo(expectedGlobal);
        assertThat(mappings.global()
                .enabled())
                .isTrue();
        assertThat(mappings.langfuse()
                .shared())
                .isEqualTo(expectedLangfuse);
        assertThat(mappings.langfuse()
                .enabled())
                .isTrue();
    }

    private static Stream<Arguments> enablementSettings() {
        return flagSettings("quarkus.ai-telemetry.devservices.enabled", "quarkus.ai-telemetry.langfuse.devservices.enabled");
    }

    private static Stream<Arguments> sharingSettings() {
        return flagSettings("quarkus.ai-telemetry.devservices.shared", "quarkus.ai-telemetry.langfuse.devservices.shared");
    }

    private static Stream<Arguments> flagSettings(String globalKey, String langfuseKey) {
        return Stream.of(
                Arguments.of(Map.of(), true, true),
                Arguments.of(Map.of(globalKey, "false"), false, false),
                Arguments.of(Map.of(globalKey, "true"), true, true),
                Arguments.of(Map.of(globalKey, "false", langfuseKey, "true"), false, true),
                Arguments.of(Map.of(globalKey, "true", langfuseKey, "false"), true, false),
                Arguments.of(Map.of(langfuseKey, "false"), true, false));
    }

    @Test
    void defaultsTheServiceNameToLangfuse() {
        var config = LangfuseDevServicesMappings.fromProperties(Map.of())
                .langfuse();

        assertThat(config.serviceName())
                .isEqualTo("langfuse");
    }

    @Test
    void overridesTheServiceNameIndependentlyOfEnablementAndSharing() {
        var config = LangfuseDevServicesMappings.fromProperties(Map.of(
                "quarkus.ai-telemetry.langfuse.devservices.service-name", "langfuse-west",
                "quarkus.ai-telemetry.devservices.shared", "false"))
                .langfuse();

        assertThat(config.serviceName())
                .isEqualTo("langfuse-west");
        assertThat(config.enabled())
                .isTrue();
        assertThat(config.shared())
                .isFalse();
    }
}
