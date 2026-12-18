package io.quarkiverse.aitelemetry.core.otel;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.jboss.logging.Logger;

import io.opentelemetry.sdk.trace.data.SpanData;

final class SpanContributionFailures {
    private static final Logger LOG = Logger.getLogger("io.quarkiverse.aitelemetry.core.otel.contributors");
    private static final int MAX_GROUPS = 10;
    private static final Predicate<String> CLASS_NAME = Pattern.compile("[a-zA-Z0-9_.$]+")
            .asMatchPredicate();
    private static final Predicate<String> METHOD_NAME = Pattern.compile("[a-zA-Z0-9_$<>]+")
            .asMatchPredicate();

    private final String providerName;
    private final int batchSize;
    private Map<FailureGroup, Integer> failures;
    private int additionalFailures;

    SpanContributionFailures(String providerName, int batchSize) {
        this.providerName = providerName;
        this.batchSize = batchSize;
    }

    void recordFailure(OtlpSpanContributor contributor, Callback callback, SpanData span, RuntimeException failure) {
        Optional<SpanContributionException> details = (failure instanceof SpanContributionException described)
                ? Optional.of(described)
                : Optional.empty();
        var cause = details.map(SpanContributionException::getCause)
                .orElse(failure);
        var attribute = details.flatMap(SpanContributionException::attribute)
                .map(key -> "%s (%s)".formatted(key.getKey(), key.getType()));
        var group = new FailureGroup(contributor.getClass(), callback, attribute,
                details.map(SpanContributionException::safeReason), cause.getClass());

        if (failures == null) {
            failures = new LinkedHashMap<>();
        }
        if ((failures.size() < MAX_GROUPS) || failures.containsKey(group)) {
            failures.merge(group, 1, Integer::sum);
        } else {
            additionalFailures++;
        }

        if (LOG.isDebugEnabled()) {
            LOG.debugf("%s traceId=%s spanId=%s%n%s", group.describe(providerName), span.getTraceId(), span.getSpanId(),
                    formatSafeFrames(cause));
        }
    }

    void reportSummaries() {
        if (failures != null) {
            for (var entry : failures.entrySet()) {
                var group = entry.getKey();
                LOG.warnf("%s failures=%d batchSize=%d. Enable DEBUG for %s for individual failures.",
                        group.describe(providerName), entry.getValue(), batchSize, LOG.getName());
            }
            if (additionalFailures > 0) {
                LOG.warnf("provider=%s additionalFailures=%d batchSize=%d. Enable DEBUG for %s for individual failures.",
                        providerName, additionalFailures, batchSize, LOG.getName());
            }
        }
    }

    private static String formatSafeFrames(Throwable cause) {
        return Arrays.stream(cause.getStackTrace())
                .filter(frame -> CLASS_NAME.test(frame.getClassName()) && METHOD_NAME.test(frame.getMethodName()))
                .map(SpanContributionFailures::formatSafeFrame)
                .collect(Collectors.joining(System.lineSeparator()));
    }

    private static String formatSafeFrame(StackTraceElement frame) {
        var line = (frame.getLineNumber() > 0) ? " (line %d)".formatted(frame.getLineNumber()) : "";
        return "at %s.%s%s".formatted(frame.getClassName(), frame.getMethodName(), line);
    }

    enum Callback {
        CONTRIBUTE("contribute"),
        MATCH_ADDITIONAL_SPAN("matchesAdditionalSpan");

        private final String methodName;

        Callback(String methodName) {
            this.methodName = methodName;
        }
    }

    private record FailureGroup(Class<?> contributor, Callback callback, Optional<String> attribute,
            Optional<String> reason, Class<?> cause) {
        private String describe(String providerName) {
            return "provider=%s contributor=%s callback=%s attribute=%s reason=%s cause=%s"
                    .formatted(providerName, contributor.getName(), callback.methodName, attribute.orElse("unspecified"),
                            reason.orElse("unspecified"), cause.getName());
        }
    }
}
