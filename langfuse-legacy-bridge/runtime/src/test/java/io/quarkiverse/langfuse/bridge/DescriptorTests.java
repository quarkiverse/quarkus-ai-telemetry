package io.quarkiverse.langfuse.bridge;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

import org.junit.jupiter.api.Test;

/**
 * Guards the descriptor the extension-maven-plugin generates for the bridge, because the registry and `quarkus update` read it.
 */
class DescriptorTests {
    private static final String DESCRIPTOR = "/META-INF/quarkus-extension.properties";
    private static final String YAML = "/META-INF/quarkus-extension.yaml";

    /**
     * A second provider of {@code io.quarkiverse.langfuse} fails every build of a project that uses the bridge (the new
     * runtime already provides it as a deprecated alias): CapabilityAggregationStep reports the duplicate.
     */
    @Test
    void declaresNoCapability() throws IOException {
        assertThat(properties().stringPropertyNames())
                .as("capability keys in %s", DESCRIPTOR)
                .noneMatch(key -> key.contains("capabilit"));
        assertThat(yaml())
                .doesNotContain("capabilities")
                .doesNotContain("provides:");
    }

    @Test
    void pointsToTheBridgeDeploymentArtifact() throws IOException {
        assertThat(properties().getProperty("deployment-artifact"))
                .startsWith("io.quarkiverse.langfuse:quarkus-langfuse-deployment:");
    }

    @Test
    void isUnlistedAndDeprecated() throws IOException {
        assertThat(yaml())
                .contains("unlisted: true")
                .contains("status: \"deprecated\"")
                .contains("artifact: \"io.quarkiverse.langfuse:quarkus-langfuse::jar:")
                .contains("requires-quarkus-core: \"[4.0,)\"")
                .contains("minimum-java-version: \"21\"");
    }

    private static Properties properties() throws IOException {
        var properties = new Properties();
        try (var in = resource(DESCRIPTOR)) {
            properties.load(in);
        }
        return properties;
    }

    private static String yaml() throws IOException {
        try (var in = resource(YAML)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static InputStream resource(String name) {
        return java.util.Objects.requireNonNull(DescriptorTests.class.getResourceAsStream(name), name);
    }
}
