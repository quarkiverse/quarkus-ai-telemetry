package io.quarkiverse.aitelemetry.langfuse.otel;

import java.util.Collection;

import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.api.common.Value;
import io.opentelemetry.sdk.common.CompletableResultCode;
import io.opentelemetry.sdk.trace.data.DelegatingSpanData;
import io.opentelemetry.sdk.trace.data.SpanData;
import io.opentelemetry.sdk.trace.export.SpanExporter;
import io.quarkiverse.aitelemetry.core.otel.GenAiMessageAttributes;
import io.quarkiverse.aitelemetry.langfuse.config.LangfuseConfig;
import io.quarkus.logging.Log;

/**
 * Adds {@code langfuse.environment} to every span on the dedicated {@code export-target=ALL}
 * path before optional filtering by {@link FilteringAISpanExporter}.
 * <p>
 * {@link GenAiMessageAttributes} resolves input and output independently from the original
 * span attributes. For each available value, this exporter uses {@link Value#asString()} to
 * populate {@code langfuse.trace.input} or {@code langfuse.trace.output}, rendering structured
 * messages as JSON and preserving strings verbatim.
 */
final class LangfuseAttributeEnrichingSpanExporter extends DelegatingSpanExporter {
    static final AttributeKey<String> LANGFUSE_ENVIRONMENT = AttributeKey.stringKey("langfuse.environment");
    static final AttributeKey<String> LANGFUSE_TRACE_INPUT = AttributeKey.stringKey("langfuse.trace.input");
    static final AttributeKey<String> LANGFUSE_TRACE_OUTPUT = AttributeKey.stringKey("langfuse.trace.output");

    private final LangfuseConfig config;

    LangfuseAttributeEnrichingSpanExporter(SpanExporter delegate, LangfuseConfig config) {
        super(delegate);
        this.config = config;
    }

    @Override
    public CompletableResultCode export(Collection<SpanData> spans) {
        Log.debug("Enriching exported spans to Langfuse");
        var enriched = spans.stream()
                .map(this::enrich)
                .toList();

        return super.export(enriched);
    }

    private SpanData enrich(SpanData span) {
        Log.debugf("Enriching span %s", span);
        var builder = span.getAttributes()
                .toBuilder()
                .put(LANGFUSE_ENVIRONMENT, this.config.environment());

        GenAiMessageAttributes.resolveInput(span.getAttributes())
                .map(Value::asString)
                .ifPresent(input -> builder.put(LANGFUSE_TRACE_INPUT, input));

        GenAiMessageAttributes.resolveOutput(span.getAttributes())
                .map(Value::asString)
                .ifPresent(output -> builder.put(LANGFUSE_TRACE_OUTPUT, output));

        var enrichedAttributes = builder.build();

        return new DelegatingSpanData(span) {
            @Override
            public Attributes getAttributes() {
                return enrichedAttributes;
            }

            @Override
            public int getTotalAttributeCount() {
                return enrichedAttributes.size();
            }
        };
    }
}
