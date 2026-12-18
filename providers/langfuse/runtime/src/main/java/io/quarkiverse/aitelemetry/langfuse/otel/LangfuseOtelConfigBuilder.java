package io.quarkiverse.aitelemetry.langfuse.otel;

import java.util.Map;
import java.util.Set;

import io.quarkiverse.aitelemetry.core.otel.DefaultOtlpConfigBuilder;
import io.quarkiverse.aitelemetry.langfuse.config.LangfuseConfig;

/**
 * Derives the built-in Quarkus OTLP exporter defaults for Langfuse.
 * Explicit endpoint, headers and protocol settings take precedence independently.
 */
public class LangfuseOtelConfigBuilder extends DefaultOtlpConfigBuilder {
    /**
     * Creates the builder for the Langfuse URL and project keys.
     */
    public LangfuseOtelConfigBuilder() {
        super("LangfuseOtelConfigSource",
                Set.of(LangfuseConfig.BASE_URL_KEY, LangfuseConfig.PUBLIC_KEY, LangfuseConfig.SECRET_KEY));
    }

    @Override
    protected String endpoint(Map<String, String> inputs) {
        return inputs.get(LangfuseConfig.BASE_URL_KEY)
                .replaceFirst("/+$", "")
                .concat("/api/public/otel");
    }

    @Override
    protected String headers(Map<String, String> inputs) {
        return "Authorization=%s".formatted(LangfuseAuthorization.basic(inputs.get(LangfuseConfig.PUBLIC_KEY),
                inputs.get(LangfuseConfig.SECRET_KEY)));
    }

    @Override
    protected String protocol() {
        return "http/protobuf";
    }
}
