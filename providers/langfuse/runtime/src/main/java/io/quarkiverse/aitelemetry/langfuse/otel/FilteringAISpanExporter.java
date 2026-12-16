package io.quarkiverse.aitelemetry.langfuse.otel;

import java.util.Collection;

import io.opentelemetry.sdk.common.CompletableResultCode;
import io.opentelemetry.sdk.trace.data.SpanData;
import io.opentelemetry.sdk.trace.export.SpanExporter;
import io.quarkiverse.aitelemetry.core.otel.AiSpanFilter;
import io.quarkus.logging.Log;

/**
 * With {@code span-filter=AI_ONLY}, exports GenAI spans, Langfuse observation spans
 * and their same-trace ancestors from the current batch.
 * <p>
 * {@link AiSpanFilter} handles GenAI detection and ancestor selection. This exporter
 * also matches spans that carry any {@code langfuse.observation.*} attribute.
 */
final class FilteringAISpanExporter extends DelegatingSpanExporter {
    private static final String LANGFUSE_OBSERVATION_PREFIX = "langfuse.observation.";

    FilteringAISpanExporter(SpanExporter delegate) {
        super(delegate);
    }

    @Override
    public CompletableResultCode export(Collection<SpanData> spans) {
        var filteredSpans = AiSpanFilter.filterWithAncestors(
                spans,
                FilteringAISpanExporter::isLangfuseObservationSpan);

        if (Log.isDebugEnabled()) {
            Log.debugf("Exporting %d spans to Langfuse", filteredSpans.size());
            filteredSpans
                    .forEach(span -> Log.debugf("Exporting span id %s (name = %s):\n%s\n", span.getSpanId(), span.getName(),
                            span));
        }

        return filteredSpans.isEmpty()
                ? CompletableResultCode.ofSuccess()
                : super.export(filteredSpans);
    }

    // Enrichment adds langfuse.environment to every span. Only observation attributes qualify a span here.
    private static boolean isLangfuseObservationSpan(SpanData span) {
        return span.getAttributes()
                .asMap()
                .keySet()
                .stream()
                .anyMatch(key -> key.getKey().startsWith(LANGFUSE_OBSERVATION_PREFIX));
    }
}
