package io.quarkiverse.aitelemetry.core.deployment;

import io.quarkus.builder.item.MultiBuildItem;

/**
 * Requests application-wide capture defaults for Quarkus LangChain4j spans.
 * A provider produces one instance from a build step when its trace export is enabled.
 * Core registers the defaults once across all requests if Quarkus LangChain4j is present,
 * OpenTelemetry tracing is enabled and {@code quarkus.ai-telemetry.langchain4j.tracing.defaults-enabled}
 * is true. Captured content may be visible to every exporter receiving those spans.
 */
public final class LangChain4jTracingDefaultsRequestBuildItem extends MultiBuildItem {
    /**
     * Creates a request for the shared capture defaults.
     */
    public LangChain4jTracingDefaultsRequestBuildItem() {
    }
}
