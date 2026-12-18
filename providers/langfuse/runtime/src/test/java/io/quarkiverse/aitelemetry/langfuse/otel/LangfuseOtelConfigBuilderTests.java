package io.quarkiverse.aitelemetry.langfuse.otel;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import io.quarkiverse.aitelemetry.langfuse.config.LangfuseConfig;
import io.smallrye.config.PropertiesConfigSource;
import io.smallrye.config.SmallRyeConfigBuilder;

class LangfuseOtelConfigBuilderTests {
    private static final String ENDPOINT = "quarkus.otel.exporter.otlp.endpoint";
    private static final String HEADERS = "quarkus.otel.exporter.otlp.headers";
    private static final String PROTOCOL = "quarkus.otel.exporter.otlp.traces.protocol";

    @ParameterizedTest
    @ValueSource(strings = { ENDPOINT, HEADERS, PROTOCOL })
    void overridesEachDefaultIndependently(String override) {
        var connection = Map.of(
                LangfuseConfig.BASE_URL_KEY, "https://collector.test/tenant///",
                LangfuseConfig.PUBLIC_KEY, "public-é",
                LangfuseConfig.SECRET_KEY, "secret-鍵");
        var expected = Map.of(ENDPOINT, "https://collector.test/tenant/api/public/otel",
                HEADERS, "Authorization=Basic ".concat(Base64.getEncoder()
                        .encodeToString("public-é:secret-鍵".getBytes(StandardCharsets.UTF_8))),
                PROTOCOL, "http/protobuf");
        var config = new LangfuseOtelConfigBuilder()
                .configBuilder(new SmallRyeConfigBuilder())
                .withSources(new PropertiesConfigSource(connection, "connection", 100),
                        new PropertiesConfigSource(Map.of(override, "explicit"), "application", 250))
                .build();

        assertThat(expected)
                .allSatisfy((key, value) -> assertThat(config.getValue(key, String.class))
                        .as(key)
                        .isEqualTo(key.equals(override) ? "explicit" : value));
    }
}
