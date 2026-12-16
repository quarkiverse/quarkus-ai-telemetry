package io.quarkiverse.aitelemetry.langfuse.it;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;

import org.eclipse.microprofile.config.ConfigProvider;
import org.eclipse.microprofile.config.spi.ConfigSource;
import org.junit.jupiter.api.Test;

import io.quarkiverse.aitelemetry.core.langchain4j.LangChain4jTracingConfigSourceFactory;
import io.quarkiverse.aitelemetry.langfuse.api.LangfuseApi;
import io.quarkiverse.aitelemetry.langfuse.client.QuarkusLangfuseAsyncClient;
import io.quarkiverse.aitelemetry.langfuse.client.QuarkusLangfuseClient;
import io.quarkiverse.aitelemetry.langfuse.otel.LangfuseSpanProcessor;
import io.quarkus.test.junit.QuarkusTest;

@QuarkusTest
class LangfuseOtelBeansTest {

    @Inject
    Instance<LangfuseSpanProcessor> langfuseSpanProcessorInstance;

    @Inject
    Instance<QuarkusLangfuseClient> quarkusLangfuseClientInstance;

    @Inject
    Instance<QuarkusLangfuseAsyncClient> quarkusLangfuseAsyncClientInstance;

    @Inject
    Instance<LangfuseApi> langfuseApiInstance;

    @Test
    void langfuseSpanProcessorBeanPresent() {
        assertThat(langfuseSpanProcessorInstance.isResolvable())
                .as("LangfuseSpanProcessor should be present when OTel is available and enabled with export-target=ALL")
                .isTrue();
    }

    @Test
    void quarkusLangfuseClientBeanPresent() {
        assertThat(quarkusLangfuseClientInstance.isResolvable())
                .as("QuarkusLangfuseClient should be present as a synthetic bean")
                .isTrue();
    }

    @Test
    void quarkusLangfuseAsyncClientBeanPresent() {
        assertThat(quarkusLangfuseAsyncClientInstance.isResolvable())
                .as("QuarkusLangfuseAsyncClient should be present as a synthetic bean")
                .isTrue();
    }

    @Test
    void langfuseApiBeanPresent() {
        assertThat(langfuseApiInstance.isResolvable())
                .as("LangfuseApi should be present as a synthetic bean")
                .isTrue();
    }

    @Test
    void skipsCaptureDefaultsWithoutLangChain4j() {
        var config = ConfigProvider.getConfig();
        assertThat(config.getConfigSources())
                .extracting(ConfigSource::getName)
                .noneMatch(name -> name.contains(LangChain4jTracingConfigSourceFactory.CONFIG_SOURCE_NAME));
        assertThat(List.of(
                LangChain4jTracingConfigSourceFactory.LC4J_TRACING_INCLUDE_PROMPT,
                LangChain4jTracingConfigSourceFactory.LC4J_TRACING_INCLUDE_COMPLETION,
                LangChain4jTracingConfigSourceFactory.LC4J_TRACING_INCLUDE_TOOL_ARGUMENTS,
                LangChain4jTracingConfigSourceFactory.LC4J_TRACING_INCLUDE_TOOL_RESULT))
                .allSatisfy(key -> assertThat(config.getOptionalValue(key, String.class))
                        .as(key)
                        .isEmpty());
    }
}
