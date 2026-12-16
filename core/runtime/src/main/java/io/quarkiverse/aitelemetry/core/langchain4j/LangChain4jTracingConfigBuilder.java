package io.quarkiverse.aitelemetry.core.langchain4j;

import io.quarkus.runtime.configuration.ConfigBuilder;
import io.smallrye.config.SmallRyeConfigBuilder;

/**
 * Adds application-wide capture defaults for Quarkus LangChain4j spans when registered
 * by the deployment module. Captured content can reach every exporter that receives those spans.
 *
 * @see LangChain4jTracingConfigSourceFactory
 */
public class LangChain4jTracingConfigBuilder implements ConfigBuilder {
    /**
     * Registers the factory that supplies the capture defaults.
     *
     * @param builder the runtime configuration builder
     * @return the builder with the capture source factory registered
     */
    @Override
    public SmallRyeConfigBuilder configBuilder(SmallRyeConfigBuilder builder) {
        return builder.withSources(new LangChain4jTracingConfigSourceFactory());
    }

    /**
     * @return the priority that determines when Quarkus runs this builder
     */
    @Override
    public int priority() {
        return Integer.MIN_VALUE + 50;
    }
}
