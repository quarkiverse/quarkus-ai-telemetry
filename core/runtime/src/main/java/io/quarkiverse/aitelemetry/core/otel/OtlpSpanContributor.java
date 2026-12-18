package io.quarkiverse.aitelemetry.core.otel;

import java.util.Set;

import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.api.common.AttributesBuilder;
import io.opentelemetry.sdk.trace.data.SpanData;

/**
 * Enriches completed spans or selects additional spans for one {@link OtlpDestination}, or both.
 * Contributors run in registration order. The last write to a key wins on this destination's copy.
 * At build time, core rejects duplicate attribute names declared by different contributors on the
 * same destination, even if the value types differ.
 * <p>
 * Core reports runtime exceptions from individual callbacks, retains partial writes and treats
 * failed matches as false. This recovery does not apply to declarations during construction.
 * We strongly recommend throwing {@link SpanContributionException} when you can provide safe context.
 * The reason and optional key name may appear verbatim in logs. Never include payloads, credentials
 * or exception messages in either field.
 * <p>
 * Under {@code io.quarkiverse.aitelemetry.core.otel.contributors}, core summarizes the first ten
 * distinct failure groups per destination and batch at WARN. One additional warning counts any
 * remaining failed calls. DEBUG includes trace and span IDs and sanitized frames for each failure.
 */
public interface OtlpSpanContributor {
    /**
     * Optionally declares keys for destination validation. Core compares {@link AttributeKey#getKey()}
     * across contributors. Declarations neither restrict writes nor grant priority during export.
     *
     * @return the keys to check for conflicts, empty by default
     */
    default Set<AttributeKey<?>> declaredAttributeKeys() {
        return Set.of();
    }

    /**
     * Adds attributes before matching. Contributors share one builder initialized from the original
     * attributes. Although duplicate declarations fail at build time, actual writes follow registration
     * order and the last write wins, including for undeclared or existing keys.
     * <p>
     * A runtime exception ends this call. Core keeps changes already made and continues with the next
     * contributor. Remove sensitive data before writing it. A later callback might fail before removing it.
     *
     * @param span the original completed span
     * @param attributes the attributes builder for this span and destination
     */
    default void contribute(SpanData span, AttributesBuilder attributes) {
    }

    /**
     * Selects additional spans under {@code AI_ONLY}. A runtime exception counts as a false result
     * for this contributor. Other contributors and the built-in GenAI rule can still select the span.
     * Core skips matching under {@code ALL}.
     *
     * @param span this destination's enriched span after all contributions
     * @return whether to include the span, false by default
     */
    default boolean matchesAdditionalSpan(SpanData span) {
        return false;
    }
}
