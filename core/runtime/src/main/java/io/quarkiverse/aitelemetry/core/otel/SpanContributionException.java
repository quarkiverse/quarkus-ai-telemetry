package io.quarkiverse.aitelemetry.core.otel;

import java.util.Objects;
import java.util.Optional;

import io.opentelemetry.api.common.AttributeKey;

/**
 * Optional diagnostic context for an {@link OtlpSpanContributor} enrichment or matching failure.
 * We strongly recommend using this exception when you can safely explain the failure.
 * Core may log the reason and key name verbatim, the key type and the cause type.
 * Use a fixed description and a non-sensitive key. Never interpolate payloads or exception
 * messages because they can contain prompts, attribute values or credentials.
 */
public final class SpanContributionException extends RuntimeException {
    private final transient AttributeKey<?> attribute;

    /**
     * Describes a failure involving a known attribute.
     *
     * @param attribute the key whose name and type may appear in logs, or {@code null} if unknown
     * @param safeReason a fixed, non-sensitive explanation
     * @param cause the underlying failure
     */
    public SpanContributionException(AttributeKey<?> attribute, String safeReason, Throwable cause) {
        super(Objects.requireNonNull(safeReason), Objects.requireNonNull(cause));
        this.attribute = attribute;
    }

    /**
     * Describes a failure without identifying an attribute.
     *
     * @param safeReason a fixed, non-sensitive explanation
     * @param cause the underlying failure
     */
    public SpanContributionException(String safeReason, Throwable cause) {
        this(null, safeReason, cause);
    }

    Optional<AttributeKey<?>> attribute() {
        return Optional.ofNullable(attribute);
    }

    String safeReason() {
        return getMessage();
    }
}
