package io.quarkiverse.aitelemetry.core.deployment;

import static io.quarkiverse.aitelemetry.core.deployment.DevServicesActivation.DISABLED;
import static io.quarkiverse.aitelemetry.core.deployment.DevServicesActivation.EXTERNAL_CONNECTION;
import static io.quarkiverse.aitelemetry.core.deployment.DevServicesActivation.RUNTIME_UNAVAILABLE;
import static io.quarkiverse.aitelemetry.core.deployment.DevServicesActivation.START_DISCOVERY;
import static io.quarkiverse.aitelemetry.core.deployment.ExampleProvider.BASE_URL_KEY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.fail;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Stream;

import org.eclipse.microprofile.config.spi.ConfigProviderResolver;
import org.jboss.logmanager.Level;
import org.jboss.logmanager.Logger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

import io.quarkiverse.aitelemetry.core.deployment.config.ProviderDevServicesConfig;
import io.quarkus.deployment.IsDockerWorking;
import io.quarkus.deployment.IsProduction;
import io.quarkus.deployment.annotations.BuildSteps;
import io.quarkus.deployment.builditem.DevServicesResultBuildItem;
import io.quarkus.deployment.builditem.DockerStatusBuildItem;
import io.quarkus.deployment.builditem.FeatureBuildItem;
import io.quarkus.deployment.dev.devservices.DevServicesConfig;
import io.quarkus.runtime.LaunchMode;
import io.quarkus.test.InMemoryLogHandler;
import io.smallrye.config.SmallRyeConfig;

class DevServicesActivationTests {
    private static final String LOCAL_URL = "http://localhost:31849";

    @ParameterizedTest
    @EnumSource(value = LaunchMode.class, names = { "NORMAL", "RUN" })
    void excludesProductionModesFromProviderActivation(LaunchMode mode) {
        var gates = AiTelemetryDevServicesProcessor.class.getAnnotation(BuildSteps.class);
        assertThat(gates.onlyIfNot())
                .contains(IsProduction.class);
        assertThat(gates.onlyIf())
                .contains(DevServicesConfig.Enabled.class);
        assertThat(new IsProduction(mode).getAsBoolean())
                .isTrue();
    }

    @ParameterizedTest
    @MethodSource("activationScenarios")
    void checksOnlyThePrerequisitesNeededForDiscovery(boolean isEnabled, boolean hasConnection, boolean isRuntimeAvailable,
            DevServicesActivation expected, List<String> expectedChecks) {
        var provider = ExampleProvider.createBuildTimeConfig(Map.of(
                "quarkus.ai-telemetry.example.devservices.enabled", Boolean.toString(isEnabled)));
        var checks = new ArrayList<String>();

        var activation = DevServicesActivation.evaluate(provider.devservices(), () -> {
            checks.add("connection");
            return hasConnection;
        }, () -> {
            checks.add("runtime");
            return isRuntimeAvailable;
        });

        assertThat(activation)
                .isEqualTo(expected);
        assertThat(checks)
                .containsExactlyElementsOf(expectedChecks);
    }

    private static Stream<Arguments> activationScenarios() {
        return Stream.of(
                Arguments.of(false, true, false, DISABLED, List.of()),
                Arguments.of(true, true, false, EXTERNAL_CONNECTION, List.of("connection")),
                Arguments.of(true, false, false, RUNTIME_UNAVAILABLE, List.of("connection", "runtime")),
                Arguments.of(true, false, true, START_DISCOVERY, List.of("connection", "runtime")));
    }

    @ParameterizedTest
    @MethodSource("connectionSettings")
    void checksEachConnectionPropertyIndependently(Map<String, String> properties, DevServicesActivation expected) {
        withProviderSettings(properties, services -> {
            assertThat(DevServicesActivation.evaluate(services, BASE_URL_KEY, () -> true))
                    .isEqualTo(expected);
            assertThat(DevServicesActivation.evaluate(services, "other.base-url", () -> true))
                    .isEqualTo(START_DISCOVERY);
        });
    }

    @Test
    void discoversOnlyEligibleProvidersAndRegistersEveryFeature() {
        withProviderSettings(Map.of(BASE_URL_KEY, LOCAL_URL), services -> {
            var disabled = ExampleProvider.createBuildTimeConfig(Map.of("quarkus.ai-telemetry.devservices.enabled", "false"))
                    .devservices();
            var providers = List.of(
                    providerExpectingNoDiscovery("example", services, BASE_URL_KEY),
                    registerProvider("other", services, "other.base-url"),
                    providerExpectingNoDiscovery("disabled", disabled, "disabled.base-url"),
                    registerProvider("another", services, "another.base-url"));
            var processor = new AiTelemetryDevServicesProcessor();
            var results = new ArrayList<DevServicesResultBuildItem>();

            assertThat(processor.registerDevServicesFeatures(providers))
                    .extracting(FeatureBuildItem::getName)
                    .containsExactlyInAnyOrder("example", "other", "disabled", "another");

            processor.startDevServices(providers, runtimeStatus(true), results::add);

            assertThat(results)
                    .extracting(DevServicesResultBuildItem::getName)
                    .containsExactlyInAnyOrder("other", "another");
        });
    }

    @Test
    void warnsAndSkipsDiscoveryWhenTheRuntimeIsUnavailable() {
        withProviderSettings(Map.of(), services -> {
            var provider = providerExpectingNoDiscovery("example", services, BASE_URL_KEY);
            var results = new ArrayList<DevServicesResultBuildItem>();

            var processor = new AiTelemetryDevServicesProcessor();
            var logger = Logger.getLogger(AiTelemetryDevServicesProcessor.class.getName());
            try (var warnings = new InMemoryLogHandler(record -> record.getLevel().equals(Level.WARN))) {
                logger.addHandler(warnings);
                try {
                    processor.startDevServices(List.of(provider), runtimeStatus(false), results::add);
                } finally {
                    logger.removeHandler(warnings);
                }
                assertThat(warnings.getRecords())
                        .singleElement()
                        .extracting(record -> record.getMessage().formatted(record.getParameters()))
                        .isEqualTo("Cannot start example because the container runtime is unavailable");
            }
            assertThat(results)
                    .isEmpty();
        });
    }

    private static ProviderDevServicesBuildItem providerExpectingNoDiscovery(String feature, ProviderDevServicesConfig services,
            String connectionProperty) {
        return registerProvider(feature, services, connectionProperty)
                .toBuilder()
                .discovery(() -> fail("Unexpected discovery for %s", feature))
                .build();
    }

    private static ProviderDevServicesBuildItem registerProvider(String feature, ProviderDevServicesConfig services,
            String connectionProperty) {
        return ProviderDevServicesBuildItem.builder()
                .feature(feature)
                .config(services)
                .connectionProperty(connectionProperty)
                .discovery(() -> DevServicesResultBuildItem.discovered()
                        .feature(feature)
                        .containerId(feature)
                        .config(Map.of())
                        .build())
                .build();
    }

    private static DockerStatusBuildItem runtimeStatus(boolean isAvailable) {
        return new DockerStatusBuildItem(new IsDockerWorking() {
            @Override
            public boolean getAsBoolean() {
                return isAvailable;
            }
        });
    }

    private static void withProviderSettings(Map<String, String> properties, Consumer<ProviderDevServicesConfig> assertions) {
        var config = ExampleProvider.createBuildTimeMappings(properties);
        var services = config.getConfigMapping(ExampleProvider.BuildTimeConfig.class)
                .devservices();

        // Give each augmentation its own configuration without replacing the test runner's config.
        var thread = Thread.currentThread();
        var original = thread.getContextClassLoader();
        var loader = new ClassLoader(original) {
        };
        var resolver = ConfigProviderResolver.instance();
        resolver.registerConfig(config, loader);
        try {
            thread.setContextClassLoader(loader);
            assertions.accept(services);
        } finally {
            thread.setContextClassLoader(original);
            resolver.releaseConfig(config);
        }
    }

    private static Stream<Arguments> connectionSettings() {
        return Stream.of(
                Arguments.of(Map.of(), START_DISCOVERY),
                Arguments.of(Map.of(BASE_URL_KEY, ""), START_DISCOVERY),
                Arguments.of(Map.of(BASE_URL_KEY, LOCAL_URL), EXTERNAL_CONNECTION),
                Arguments.of(Map.of(BASE_URL_KEY, "${unresolved.url}"), EXTERNAL_CONNECTION),
                Arguments.of(Map.of("quarkus.ai-telemetry.devservices.enabled", "false",
                        "quarkus.ai-telemetry.example.devservices.enabled", "true", BASE_URL_KEY, LOCAL_URL),
                        EXTERNAL_CONNECTION),
                Arguments.of(Map.of(SmallRyeConfig.SMALLRYE_CONFIG_PROFILE, "dev", "%test.example.base-url", LOCAL_URL),
                        START_DISCOVERY),
                Arguments.of(Map.of(SmallRyeConfig.SMALLRYE_CONFIG_PROFILE, "dev", "%dev.example.base-url", LOCAL_URL),
                        EXTERNAL_CONNECTION),
                Arguments.of(Map.of("example.public-key", "public"), START_DISCOVERY),
                Arguments.of(Map.of("example.secret-key", "secret"), START_DISCOVERY),
                Arguments.of(Map.of("example.public-key", "public", "example.secret-key", "secret"), START_DISCOVERY));
    }
}
