package io.quarkiverse.aitelemetry.langfuse.deployment;

import org.jboss.jandex.DotName;

import io.quarkiverse.aitelemetry.langfuse.api.LangfuseApi;
import io.quarkiverse.aitelemetry.langfuse.client.QuarkusLangfuseAsyncClient;
import io.quarkiverse.aitelemetry.langfuse.client.QuarkusLangfuseClient;
import io.quarkiverse.aitelemetry.langfuse.config.LangfuseConfig;

public final class DotNames {
    public static final DotName QUARKUS_LANGFUSE_CLIENT = DotName.createSimple(QuarkusLangfuseClient.class);
    public static final DotName QUARKUS_LANGFUSE_ASYNC_CLIENT = DotName.createSimple(QuarkusLangfuseAsyncClient.class);
    public static final DotName LANGFUSE_API = DotName.createSimple(LangfuseApi.class);
    public static final DotName LANGFUSE_CONFIG = DotName.createSimple(LangfuseConfig.class);

    private DotNames() {
    }
}
