package io.quarkiverse.aitelemetry.core.deployment;

import static io.quarkiverse.aitelemetry.core.config.ExportTarget.ADDITIONAL_EXPORTER;
import static io.quarkiverse.aitelemetry.core.config.ExportTarget.DEFAULT_EXPORTER;
import static io.quarkiverse.aitelemetry.core.config.SpanFilterType.AI_ONLY;
import static io.quarkiverse.aitelemetry.core.config.SpanFilterType.ALL;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import io.quarkiverse.aitelemetry.core.config.AiTelemetryConfig;
import io.quarkiverse.aitelemetry.core.config.ExportTarget;
import io.quarkiverse.aitelemetry.core.config.OtlpProxyOptionsConfig;
import io.quarkiverse.aitelemetry.core.config.SpanFilterType;
import io.quarkiverse.aitelemetry.core.deployment.config.AiTelemetryBuildTimeConfig;

class ProviderConfigInheritanceTests {
    @Test
    void inheritsBuiltInDefaultsWithoutAnySettings() {
        var config = ExampleProvider.createBuildTimeConfig(Map.of());

        assertThat(config.devservices()
                .enabled())
                .isTrue();
        assertThat(config.devservices()
                .shared())
                .isTrue();
        assertThat(config.devservices()
                .serviceName())
                .isEqualTo("example");
        assertThat(config.otel()
                .enabled())
                .isTrue();
    }

    @ParameterizedTest
    @CsvSource({
            "false, true, true",
            "true, false, true",
            "true, true, false"
    })
    void inheritsGlobalPreferencesIndependently(boolean isDevServicesEnabled, boolean isShared, boolean isTracingEnabled) {
        var config = ExampleProvider.createBuildTimeConfig(Map.of(
                "quarkus.ai-telemetry.devservices.enabled", Boolean.toString(isDevServicesEnabled),
                "quarkus.ai-telemetry.devservices.shared", Boolean.toString(isShared),
                "quarkus.ai-telemetry.otel.enabled", Boolean.toString(isTracingEnabled)));

        assertThat(config.devservices()
                .enabled())
                .isEqualTo(isDevServicesEnabled);
        assertThat(config.devservices()
                .shared())
                .isEqualTo(isShared);
        assertThat(config.otel()
                .enabled())
                .isEqualTo(isTracingEnabled);
    }

    @Test
    void inheritsQuarkusOpenTelemetryDisablementThroughTheGlobalDefault() {
        var config = ExampleProvider.createBuildTimeConfig(Map.of("quarkus.otel.enabled", "false"));

        assertThat(config.otel()
                .enabled())
                .isFalse();
    }

    @ParameterizedTest
    @MethodSource("devServicesEnablementSettings")
    void resolvesDevServicesEnablementIndependentlyOfSharing(Map<String, String> properties,
            boolean expectedGlobal, boolean expectedProvider) {
        var config = ExampleProvider.createBuildTimeMappings(properties);
        var global = config.getConfigMapping(AiTelemetryBuildTimeConfig.class)
                .devservices();
        var provider = config.getConfigMapping(ExampleProvider.BuildTimeConfig.class)
                .devservices();

        assertThat(global.enabled())
                .isEqualTo(expectedGlobal);
        assertThat(global.shared())
                .isTrue();
        assertThat(provider.enabled())
                .isEqualTo(expectedProvider);
        assertThat(provider.shared())
                .isTrue();
    }

    @ParameterizedTest
    @MethodSource("devServicesSharingSettings")
    void resolvesDevServicesSharingIndependentlyOfEnablement(Map<String, String> properties,
            boolean expectedGlobal, boolean expectedProvider) {
        var config = ExampleProvider.createBuildTimeMappings(properties);
        var global = config.getConfigMapping(AiTelemetryBuildTimeConfig.class)
                .devservices();
        var provider = config.getConfigMapping(ExampleProvider.BuildTimeConfig.class)
                .devservices();

        assertThat(global.shared())
                .isEqualTo(expectedGlobal);
        assertThat(global.enabled())
                .isTrue();
        assertThat(provider.shared())
                .isEqualTo(expectedProvider);
        assertThat(provider.enabled())
                .isTrue();
    }

    private static Stream<Arguments> devServicesEnablementSettings() {
        return devServicesFlagSettings("quarkus.ai-telemetry.devservices.enabled",
                "quarkus.ai-telemetry.example.devservices.enabled");
    }

    private static Stream<Arguments> devServicesSharingSettings() {
        return devServicesFlagSettings("quarkus.ai-telemetry.devservices.shared",
                "quarkus.ai-telemetry.example.devservices.shared");
    }

    private static Stream<Arguments> devServicesFlagSettings(String globalKey, String providerKey) {
        return Stream.of(
                Arguments.of(Map.of(), true, true),
                Arguments.of(Map.of(globalKey, "false"), false, false),
                Arguments.of(Map.of(globalKey, "true"), true, true),
                Arguments.of(Map.of(globalKey, "false", providerKey, "true"), false, true),
                Arguments.of(Map.of(globalKey, "true", providerKey, "false"), true, false),
                Arguments.of(Map.of(providerKey, "false"), true, false));
    }

    @Test
    void overridesTheExampleServiceNameWithoutChangingSharing() {
        var provider = ExampleProvider.createBuildTimeConfig(Map.of(
                "quarkus.ai-telemetry.example.devservices.service-name", "example-west"));
        var services = provider.devservices();

        assertThat(services.serviceName())
                .isEqualTo("example-west");
        assertThat(services.shared())
                .isTrue();
    }

    @ParameterizedTest
    @CsvSource({
            "true, false",
            "false, true"
    })
    void overridesGlobalTracingPreference(boolean isGlobalEnabled, boolean isProviderEnabled) {
        var config = ExampleProvider.createBuildTimeConfig(Map.of(
                "quarkus.ai-telemetry.otel.enabled", Boolean.toString(isGlobalEnabled),
                "quarkus.ai-telemetry.example.otel.enabled", Boolean.toString(isProviderEnabled)));

        assertThat(config.otel()
                .enabled())
                .isEqualTo(isProviderEnabled);
    }

    @Test
    void keepsLangChain4jCaptureDefaultsDisabledWhenTheProviderOptsIntoTracing() {
        var config = ExampleProvider.createBuildTimeMappings(Map.of(
                "quarkus.ai-telemetry.langchain4j.tracing.defaults-enabled", "false",
                "quarkus.ai-telemetry.example.otel.enabled", "true"));

        assertThat(config.getConfigMapping(ExampleProvider.BuildTimeConfig.class)
                .otel()
                .enabled())
                .isTrue();
        assertThat(config.getConfigMapping(AiTelemetryBuildTimeConfig.class)
                .langchain4j()
                .tracing()
                .defaultsEnabled())
                .isFalse();
    }

    @ParameterizedTest
    @MethodSource("exportTargetSettings")
    void resolvesProviderExportTargetAtBuildTime(Map<String, String> properties,
            ExportTarget expectedGlobal, ExportTarget expectedProvider) {
        var config = ExampleProvider.createBuildTimeMappings(properties);
        var global = config.getConfigMapping(AiTelemetryBuildTimeConfig.class)
                .otel();
        var provider = config.getConfigMapping(ExampleProvider.BuildTimeConfig.class)
                .otel();

        assertThat(global.exportTarget())
                .isEqualTo(expectedGlobal);
        assertThat(provider.exportTarget())
                .isEqualTo(expectedProvider);
    }

    private static Stream<Arguments> exportTargetSettings() {
        var global = "quarkus.ai-telemetry.otel.export-target";
        var provider = "quarkus.ai-telemetry.example.otel.export-target";
        return Stream.of(
                Arguments.of(Map.of(), ADDITIONAL_EXPORTER, ADDITIONAL_EXPORTER),
                Arguments.of(Map.of(global, "ADDITIONAL_EXPORTER"), ADDITIONAL_EXPORTER, ADDITIONAL_EXPORTER),
                Arguments.of(Map.of(global, "DEFAULT_EXPORTER"), DEFAULT_EXPORTER, DEFAULT_EXPORTER),
                Arguments.of(Map.of(global, "ADDITIONAL_EXPORTER", provider, "DEFAULT_EXPORTER"),
                        ADDITIONAL_EXPORTER, DEFAULT_EXPORTER),
                Arguments.of(Map.of(global, "DEFAULT_EXPORTER", provider, "ADDITIONAL_EXPORTER"),
                        DEFAULT_EXPORTER, ADDITIONAL_EXPORTER),
                Arguments.of(Map.of(provider, "DEFAULT_EXPORTER"), ADDITIONAL_EXPORTER, DEFAULT_EXPORTER));
    }

    @ParameterizedTest
    @MethodSource("spanFilterSettings")
    void resolvesProviderSpanFilterAtRuntime(Map<String, String> properties,
            SpanFilterType expectedGlobal, SpanFilterType expectedProvider) {
        var config = ExampleProvider.createRuntimeMappings(properties);
        var global = config.getConfigMapping(AiTelemetryConfig.class)
                .otel();
        var provider = config.getConfigMapping(ExampleProvider.RuntimeConfig.class)
                .otel();

        assertThat(global.spanFilter())
                .isEqualTo(expectedGlobal);
        assertThat(provider.spanFilter())
                .isEqualTo(expectedProvider);
    }

    private static Stream<Arguments> spanFilterSettings() {
        var global = "quarkus.ai-telemetry.otel.span-filter";
        var provider = "quarkus.ai-telemetry.example.otel.span-filter";
        return Stream.of(
                Arguments.of(Map.of(), AI_ONLY, AI_ONLY),
                Arguments.of(Map.of(global, "AI_ONLY"), AI_ONLY, AI_ONLY),
                Arguments.of(Map.of(global, "ALL"), ALL, ALL),
                Arguments.of(Map.of(global, "AI_ONLY", provider, "ALL"), AI_ONLY, ALL),
                Arguments.of(Map.of(global, "ALL", provider, "AI_ONLY"), ALL, AI_ONLY),
                Arguments.of(Map.of(provider, "ALL"), AI_ONLY, ALL));
    }

    @Test
    void leavesTlsAndProxySettingsUnsetByDefault() {
        var otel = ExampleProvider.createRuntimeConfig(Map.of())
                .otel();

        assertThat(otel.tlsConfigurationName())
                .isEmpty();
        assertThat(otel.proxyOptions())
                .returns(false, OtlpProxyOptionsConfig::enabled)
                .returns(Optional.empty(), OtlpProxyOptionsConfig::host)
                .returns(OptionalInt.empty(), OtlpProxyOptionsConfig::port)
                .returns(Optional.empty(), OtlpProxyOptionsConfig::username)
                .returns(Optional.empty(), OtlpProxyOptionsConfig::password);
    }

    @Test
    void inheritsOnlyTheTlsNameFromTheQuarkusTracesExporter() {
        var otel = ExampleProvider.createRuntimeConfig(Map.of(
                "quarkus.otel.exporter.otlp.traces.tls-configuration-name", "shared",
                "quarkus.otel.exporter.otlp.traces.proxy-options.enabled", "true",
                "quarkus.otel.exporter.otlp.traces.proxy-options.host", "shared.test"))
                .otel();

        assertThat(otel.tlsConfigurationName())
                .contains("shared");
        assertThat(otel.proxyOptions())
                .returns(false, OtlpProxyOptionsConfig::enabled)
                .returns(Optional.empty(), OtlpProxyOptionsConfig::host);
    }

    @Test
    void allowsAnExplicitProxyHostWithoutAPortOrCredentials() {
        var proxy = ExampleProvider.createRuntimeConfig(Map.of(
                "quarkus.ai-telemetry.example.otel.proxy-options.enabled", "true",
                "quarkus.ai-telemetry.example.otel.proxy-options.host", "proxy.test"))
                .otel()
                .proxyOptions();

        assertThat(proxy)
                .returns(true, OtlpProxyOptionsConfig::enabled)
                .returns(Optional.of("proxy.test"), OtlpProxyOptionsConfig::host)
                .returns(OptionalInt.empty(), OtlpProxyOptionsConfig::port)
                .returns(Optional.empty(), OtlpProxyOptionsConfig::username)
                .returns(Optional.empty(), OtlpProxyOptionsConfig::password);
    }

    @Test
    void bindsProviderTlsAndProxyOverridesIndependently() {
        var otel = ExampleProvider.createRuntimeConfig(Map.of(
                "quarkus.otel.exporter.otlp.traces.tls-configuration-name", "shared",
                "quarkus.ai-telemetry.example.otel.tls-configuration-name", "provider",
                "quarkus.ai-telemetry.example.otel.proxy-options.enabled", "true",
                "quarkus.ai-telemetry.example.otel.proxy-options.host", "proxy.test",
                "quarkus.ai-telemetry.example.otel.proxy-options.port", "8123",
                "quarkus.ai-telemetry.example.otel.proxy-options.username", "user",
                "quarkus.ai-telemetry.example.otel.proxy-options.password", "test"))
                .otel();

        assertThat(otel.tlsConfigurationName())
                .contains("provider");
        assertThat(otel.proxyOptions())
                .returns(true, OtlpProxyOptionsConfig::enabled)
                .returns(Optional.of("proxy.test"), OtlpProxyOptionsConfig::host)
                .returns(OptionalInt.of(8123), OtlpProxyOptionsConfig::port)
                .returns(Optional.of("user"), OtlpProxyOptionsConfig::username)
                .returns(Optional.of("test"), OtlpProxyOptionsConfig::password);
    }
}
