package io.quarkiverse.aitelemetry.core.langchain4j;

import java.util.List;
import java.util.Map;
import java.util.OptionalInt;

import org.eclipse.microprofile.config.spi.ConfigSource;

import io.smallrye.config.ConfigSourceContext;
import io.smallrye.config.ConfigSourceFactory;
import io.smallrye.config.PropertiesConfigSource;

/**
 * Supplies defaults for capturing prompts, completions, tool arguments and tool results
 * in Quarkus LangChain4j spans. Applications can override each setting independently.
 *
 * @see LangChain4jTracingConfigBuilder
 */
public class LangChain4jTracingConfigSourceFactory implements ConfigSourceFactory {
    /**
     * Source ordinal below application properties, environment variables and system properties.
     */
    public static final int ORDINAL = 50;

    /**
     * Name of the capture source in configuration diagnostics.
     */
    public static final String CONFIG_SOURCE_NAME = "LangChain4jTracingConfigSource";

    /**
     * Controls whether spans include prompts.
     */
    public static final String LC4J_TRACING_INCLUDE_PROMPT = "quarkus.langchain4j.tracing.include-prompt";

    /**
     * Controls whether spans include model completions.
     */
    public static final String LC4J_TRACING_INCLUDE_COMPLETION = "quarkus.langchain4j.tracing.include-completion";

    /**
     * Controls whether spans include tool arguments.
     */
    public static final String LC4J_TRACING_INCLUDE_TOOL_ARGUMENTS = "quarkus.langchain4j.tracing.include-tool-arguments";

    /**
     * Controls whether spans include tool results.
     */
    public static final String LC4J_TRACING_INCLUDE_TOOL_RESULT = "quarkus.langchain4j.tracing.include-tool-result";

    private static final Map<String, String> PROPERTIES = Map.of(
            LC4J_TRACING_INCLUDE_PROMPT, "true",
            LC4J_TRACING_INCLUDE_COMPLETION, "true",
            LC4J_TRACING_INCLUDE_TOOL_ARGUMENTS, "true",
            LC4J_TRACING_INCLUDE_TOOL_RESULT, "true");

    /**
     * Creates a single source that enables all four capture settings by default.
     *
     * @param context the configuration context, unused because the defaults are constant
     * @return the capture source at ordinal {@value #ORDINAL}
     */
    @Override
    public Iterable<ConfigSource> getConfigSources(ConfigSourceContext context) {
        return List.of(new PropertiesConfigSource(PROPERTIES, CONFIG_SOURCE_NAME, ORDINAL));
    }

    /**
     * @return the factory initialization priority. The source {@link #ORDINAL} determines value precedence.
     */
    @Override
    public OptionalInt getPriority() {
        return OptionalInt.of(Integer.MIN_VALUE + 100);
    }
}
