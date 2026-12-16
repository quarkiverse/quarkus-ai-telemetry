package io.quarkiverse.aitelemetry.core.deployment;

import static io.quarkiverse.aitelemetry.core.deployment.DevServicesActivation.DISABLED;
import static io.quarkiverse.aitelemetry.core.deployment.DevServicesActivation.EXTERNAL_CONNECTION;
import static io.quarkiverse.aitelemetry.core.deployment.DevServicesActivation.RUNTIME_UNAVAILABLE;
import static io.quarkiverse.aitelemetry.core.deployment.DevServicesActivation.START_DISCOVERY;
import static io.quarkiverse.aitelemetry.core.deployment.ExampleProvider.BASE_URL_KEY;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.eclipse.microprofile.config.spi.ConfigProviderResolver;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import io.smallrye.config.SmallRyeConfig;

class DevServicesActivationTests {
    private static final String LOCAL_URL = "http://localhost:31849";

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
            assertThat(DevServicesActivation.evaluate(services, BASE_URL_KEY, () -> true))
                    .isEqualTo(expected);
            assertThat(DevServicesActivation.evaluate(services, "other.base-url", () -> true))
                    .isEqualTo(START_DISCOVERY);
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
