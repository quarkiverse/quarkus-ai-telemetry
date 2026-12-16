package io.quarkiverse.aitelemetry.core.otel;

import static io.opentelemetry.semconv.incubating.GenAiIncubatingAttributes.GEN_AI_CONVERSATION_ID;

import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.sdk.trace.data.SpanData;

/**
 * Selects AI spans and their ancestors from a single OpenTelemetry export batch.
 * Providers can supplement the GenAI rule with their own matching criteria.
 */
public final class AiSpanFilter {
    private static final String GEN_AI_PREFIX = "gen_ai.";

    private AiSpanFilter() {
    }

    /**
     * Checks for an attribute with the case-sensitive prefix {@code gen_ai.}.
     * A propagated {@code gen_ai.conversation.id} alone does not qualify a span.
     * The conversation ID key is excluded regardless of case.
     *
     * @param span the span to inspect
     * @return whether the span has a qualifying GenAI attribute
     */
    public static boolean isGenAiSpan(SpanData span) {
        return span.getAttributes()
                .asMap()
                .keySet()
                .stream()
                .map(AttributeKey::getKey)
                .anyMatch(key -> key.startsWith(GEN_AI_PREFIX) && !GEN_AI_CONVERSATION_ID.getKey().equalsIgnoreCase(key));
    }

    /**
     * Selects spans that match {@link #isGenAiSpan(SpanData)} and their same-trace ancestors
     * available in this batch.
     *
     * @param spans the export batch in encounter order
     * @return an immutable list in batch order with each trace ID and span ID pair included at most once
     */
    public static List<SpanData> filterWithAncestors(Collection<SpanData> spans) {
        return filterWithAncestors(spans, span -> false);
    }

    /**
     * Selects spans that match either {@link #isGenAiSpan(SpanData)} or the provider predicate.
     * Follows parent IDs within the same trace until a parent is missing from the batch or
     * already selected. The first occurrence of each trace ID and span ID pair represents that span.
     *
     * @param spans the export batch in encounter order
     * @param additionalPredicate the provider's rule for selecting additional spans
     * @return an immutable list of matches and their ancestors in batch order, without duplicates
     */
    public static List<SpanData> filterWithAncestors(Collection<SpanData> spans, Predicate<SpanData> additionalPredicate) {
        var spansByKey = spans.stream()
                .collect(Collectors.toMap(SpanKey::new, Function.identity(), (first, duplicate) -> first, LinkedHashMap::new));

        // Keep the traversal sequential so all ancestor walks share the same visited keys.
        var visited = new HashSet<SpanKey>();
        var selected = spansByKey.values()
                .stream()
                .filter(span -> isGenAiSpan(span) || additionalPredicate.test(span))
                .flatMap(span -> Stream.iterate(span, Objects::nonNull,
                        current -> spansByKey.get(new SpanKey(span.getTraceId(), current.getParentSpanId())))
                        .map(SpanKey::new)
                        .takeWhile(visited::add))
                .collect(Collectors.toUnmodifiableSet());

        return spansByKey.entrySet()
                .stream()
                .filter(entry -> selected.contains(entry.getKey()))
                .map(Map.Entry::getValue)
                .toList();
    }

    private record SpanKey(String traceId, String spanId) {
        private SpanKey(SpanData span) {
            this(span.getTraceId(), span.getSpanId());
        }
    }
}
