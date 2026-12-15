package io.quarkiverse.aitelemetry.core.config;

/**
 * Selects the OpenTelemetry spans a provider includes in a trace.
 */
public enum SpanFilterType {
    /**
     * Include spans for AI operations, such as model calls and tool executions,
     * and their ancestors to preserve the context of each operation.
     */
    AI_ONLY,

    /**
     * Include all spans, even those unrelated to AI operations.
     */
    ALL
}
