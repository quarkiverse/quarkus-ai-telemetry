package io.quarkiverse.aitelemetry.core.otel;

import static io.quarkiverse.aitelemetry.core.config.SpanFilterType.ALL;
import static io.quarkiverse.aitelemetry.core.otel.OtlpDestinationTests.exampleDestinationBuilder;
import static io.quarkiverse.aitelemetry.core.otel.OtlpSpanExportPipelineTests.exampleBatch;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

import org.jboss.logmanager.Level;
import org.jboss.logmanager.Logger;
import org.jboss.logmanager.formatters.PatternFormatter;
import org.jboss.logmanager.handlers.QueueHandler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.AutoClose;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Isolated;

import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.api.common.AttributesBuilder;
import io.opentelemetry.sdk.common.CompletableResultCode;
import io.opentelemetry.sdk.trace.data.SpanData;
import io.opentelemetry.sdk.trace.export.SpanExporter;

@Isolated
class SpanContributionFailuresTests {
    private static final String CONTRIBUTORS = "io.quarkiverse.aitelemetry.core.otel.contributors";
    private static final String FILTER = "io.quarkiverse.aitelemetry.core.otel.filter";
    private static final AttributeKey<String> PARTIAL = AttributeKey.stringKey("example.partial");
    private static final AttributeKey<String> LATER = AttributeKey.stringKey("example.later");
    private static final AttributeKey<Long> TOKENS = AttributeKey.longKey("example.tokens");

    @AutoClose
    final QueueHandler logs = new QueueHandler(64);
    @AutoClose
    final AutoCloseable contributorCapture = captureLogs(CONTRIBUTORS);
    @AutoClose
    final AutoCloseable filterCapture = captureLogs(FILTER);

    private AutoCloseable captureLogs(String category) {
        var logger = Logger.getLogger(category);
        var previousLevel = logger.getLevel();
        logger.addHandler(logs);
        logger.setLevel(Level.DEBUG);
        return () -> {
            logger.removeHandler(logs);
            logger.setLevel(previousLevel);
        };
    }

    @AfterEach
    void excludesSensitiveDataAndThrowablesFromAllDiagnostics() {
        assertThat(logs.getQueue())
                .allSatisfy(record -> {
                    assertThat(record.getThrown())
                            .isNull();
                    assertThat(new PatternFormatter("%s").format(record))
                            .doesNotContain("secret", "private-id", "example.partial", "example.later", "broken");
                });
    }

    @Test
    void retainsPartialWritesAndContinuesWithLaterContributorsAndSpans() {
        var batch = exampleBatch();
        var failing = new OtlpSpanContributor() {
            @Override
            public void contribute(SpanData span, AttributesBuilder attributes) {
                if (span == batch.getFirst()) {
                    attributes.put(PARTIAL, "retained");
                    throw new IllegalArgumentException("secret credential");
                }
            }
        };
        var later = new OtlpSpanContributor() {
            @Override
            public void contribute(SpanData span, AttributesBuilder attributes) {
                attributes.put(LATER, "last");
            }
        };
        var destination = exampleDestinationBuilder(ALL)
                .addSpanContributors(failing, later)
                .build();
        var recorder = new RecordingSpanExporter();
        try (var pipeline = new OtlpSpanExportPipeline("east", destination, recorder)) {
            assertThat(pipeline.export(batch))
                    .returns(true, CompletableResultCode::isSuccess);
        }

        var exported = recorder.exportedSpans();
        assertThat(exported)
                .hasSize(5)
                .allSatisfy(span -> assertThat(span.getAttributes()
                        .get(LATER))
                        .isEqualTo("last"));
        assertThat(exported.getFirst())
                .returns(3, SpanData::getTotalAttributeCount)
                .returns("retained", span -> span.getAttributes()
                        .get(PARTIAL));
        assertThat(batch.getFirst()
                .getAttributes()
                .asMap())
                .doesNotContainKeys(PARTIAL, LATER);
        assertThat(warnings())
                .containsExactly(("provider=east contributor=%s callback=contribute attribute=unspecified reason=unspecified "
                        + "cause=java.lang.IllegalArgumentException failures=1 batchSize=5. Enable DEBUG for %s for individual failures.")
                        .formatted(failing.getClass().getName(), CONTRIBUTORS));
    }

    @Test
    void treatsFailedMatchesAsFalseAndKeepsOtherMatchesAndAncestors() {
        var failing = new OtlpSpanContributor() {
            @Override
            public boolean matchesAdditionalSpan(SpanData span) {
                throw new IllegalStateException("secret value");
            }
        };
        var matcher = new OtlpSpanContributor() {
            @Override
            public boolean matchesAdditionalSpan(SpanData span) {
                return "child".equals(span.getName());
            }
        };
        var destination = exampleDestinationBuilder()
                .addSpanContributors(failing, matcher)
                .build();
        var recorder = new RecordingSpanExporter();
        try (var pipeline = new OtlpSpanExportPipeline("west", destination, recorder)) {
            pipeline.export(exampleBatch());
        }

        assertThat(recorder.exportedSpans())
                .extracting(SpanData::getName)
                .containsExactly("child", "parent", "chat");
        assertThat(warnings())
                .singleElement()
                .asString()
                .contains("provider=west", "callback=matchesAdditionalSpan", "failures=4 batchSize=5");
        assertThat(messages(FILTER, Level.DEBUG))
                .containsExactly("Selected 3 of 5 spans for west with span filter AI_ONLY");
    }

    @Test
    void reportsBothCallbacksBeforeSkippingAnEmptySelectionWithoutInferringAKey() {
        var failing = new OtlpSpanContributor() {
            @Override
            public Set<AttributeKey<?>> declaredAttributeKeys() {
                return Set.of(PARTIAL, TOKENS);
            }

            @Override
            public void contribute(SpanData span, AttributesBuilder attributes) {
                try {
                    attributes.put(TOKENS, Long.parseLong(span.getName()));
                } catch (NumberFormatException cause) {
                    cause.addSuppressed(new IllegalStateException("secret suppressed"));
                    cause.setStackTrace(new StackTraceElement[] {
                            new StackTraceElement("example.Reader", "convert", "/secret/path", 47),
                            new StackTraceElement("broken\nframe", "convert", "secret", 1),
                            new StackTraceElement("example.Reader", "broken method", "secret", 2)
                    });
                    throw new SpanContributionException(TOKENS, "Invalid token count", cause);
                }
            }

            @Override
            public boolean matchesAdditionalSpan(SpanData span) {
                throw new SpanContributionException("Invalid observation", new IllegalArgumentException("secret message"));
            }
        };
        var destination = exampleDestinationBuilder()
                .addSpanContributor(failing)
                .build();
        var batch = RecordingSpanExporter.recordSpans(tracer -> tracer.spanBuilder("secret span")
                .setAttribute("example.prompt", "secret prompt")
                .startSpan()
                .end());
        var delegate = mock(SpanExporter.class);
        try (var pipeline = new OtlpSpanExportPipeline("east", destination, delegate)) {
            assertThat(pipeline.export(batch))
                    .returns(true, CompletableResultCode::isDone)
                    .returns(true, CompletableResultCode::isSuccess);
            verifyNoInteractions(delegate);
        }

        assertThat(warnings())
                .satisfiesExactly(
                        warning -> assertThat(warning)
                                .contains("callback=contribute attribute=example.tokens (LONG) reason=Invalid token count",
                                        "cause=java.lang.NumberFormatException"),
                        warning -> assertThat(warning)
                                .contains("callback=matchesAdditionalSpan attribute=unspecified reason=Invalid observation",
                                        "cause=java.lang.IllegalArgumentException"))
                .allSatisfy(warning -> assertThat(warning)
                        .contains("failures=1 batchSize=1", CONTRIBUTORS)
                        .doesNotContain("traceId=", "spanId=", "example.Reader"));
        var span = batch.getFirst();
        assertThat(messages(CONTRIBUTORS, Level.DEBUG))
                .hasSize(2)
                .allSatisfy(detail -> assertThat(detail)
                        .contains("provider=east", failing.getClass().getName(), "traceId=".concat(span.getTraceId()),
                                "spanId=".concat(span.getSpanId())))
                .first()
                .asString()
                .endsWith("at example.Reader.convert (line 47)");
    }

    @Test
    void avoidsReadingStackFramesUnlessDebugIsEnabled() {
        Logger.getLogger(CONTRIBUTORS)
                .setLevel(Level.WARN);
        var cause = mock(IllegalArgumentException.class);
        var failing = new OtlpSpanContributor() {
            @Override
            public void contribute(SpanData span, AttributesBuilder attributes) {
                throw new SpanContributionException("Invalid input", cause);
            }
        };
        var destination = exampleDestinationBuilder(ALL)
                .addSpanContributor(failing)
                .build();
        try (var pipeline = new OtlpSpanExportPipeline("east", destination, new RecordingSpanExporter())) {
            pipeline.export(exampleBatch());
        }

        verify(cause, never())
                .getStackTrace();
        assertThat(warnings())
                .singleElement()
                .asString()
                .contains("failures=5 batchSize=5");
        assertThat(messages(CONTRIBUTORS, Level.DEBUG))
                .isEmpty();
    }

    @Test
    void distinguishesAttributeTypesReasonsAndCauseTypesWithinOneCallback() {
        record InvalidValue(AttributeKey<?> key, String reason, RuntimeException cause) implements OtlpSpanContributor {
            @Override
            public void contribute(SpanData span, AttributesBuilder attributes) {
                throw new SpanContributionException(key, reason, cause);
            }
        }
        var text = AttributeKey.stringKey(TOKENS.getKey());
        var destination = exampleDestinationBuilder(ALL)
                .addSpanContributors(
                        new InvalidValue(TOKENS, "Invalid count", new NumberFormatException("secret one")),
                        new InvalidValue(TOKENS, "Invalid count", new NumberFormatException("secret two")),
                        new InvalidValue(text, "Invalid count", new NumberFormatException()),
                        new InvalidValue(TOKENS, "Missing count", new NumberFormatException()),
                        new InvalidValue(TOKENS, "Invalid count", new IllegalArgumentException()))
                .build();
        try (var pipeline = new OtlpSpanExportPipeline("east", destination, new RecordingSpanExporter())) {
            pipeline.export(List.of(exampleBatch().getFirst()));
        }

        assertThat(warnings())
                .satisfiesExactly(
                        message -> assertThat(message)
                                .contains("example.tokens (LONG)", "failures=2 batchSize=1"),
                        message -> assertThat(message)
                                .contains("example.tokens (STRING)", "failures=1 batchSize=1"),
                        message -> assertThat(message)
                                .contains("reason=Missing count", "failures=1 batchSize=1"),
                        message -> assertThat(message)
                                .contains("cause=java.lang.IllegalArgumentException", "failures=1 batchSize=1"));
    }

    @Test
    void reportsTenGroupsWithoutAnOverflowWarning() {
        var destination = exampleDestinationBuilder(ALL)
                .addSpanContributor(new DistinctFailures())
                .build();
        var batch = numberedSpans(IntStream.rangeClosed(1, 10));
        try (var pipeline = new OtlpSpanExportPipeline("west", destination, new RecordingSpanExporter())) {
            pipeline.export(batch);
        }

        assertThat(warnings())
                .hasSize(10)
                .allSatisfy(message -> assertThat(message)
                        .contains("failures=1 batchSize=10")
                        .doesNotContain("additionalFailures"));
    }

    @Test
    void limitsOnlySummariesAndResetsCountsForEachBatchAndDestination() {
        var destination = exampleDestinationBuilder(ALL)
                .addSpanContributor(new DistinctFailures())
                .build();
        var batch = numberedSpans(IntStream.of(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 1, 11, 12));
        var west = new RecordingSpanExporter();
        var east = new RecordingSpanExporter();
        try (var first = new OtlpSpanExportPipeline("west", destination, west);
                var second = new OtlpSpanExportPipeline("east", destination, east)) {
            first.export(batch);
            second.export(List.of(batch.getLast()));
            first.export(List.of(batch.getLast()));
        }

        assertThat(west.exportedSpans())
                .hasSize(15);
        assertThat(east.exportedSpans())
                .hasSize(1);
        var summaries = warnings();
        assertThat(summaries)
                .hasSize(13)
                .allSatisfy(summary -> assertThat(summary)
                        .contains("Enable DEBUG", CONTRIBUTORS)
                        .doesNotContain("traceId=", "spanId=", "example.11 (LONG)"));
        assertThat(summaries.getFirst())
                .contains("example.1 (LONG)", "failures=2 batchSize=14");
        assertThat(summaries.subList(1, 10))
                .allSatisfy(summary -> assertThat(summary)
                        .contains("failures=1 batchSize=14"));
        assertThat(summaries.get(10))
                .contains("provider=west additionalFailures=3 batchSize=14");
        assertThat(summaries.get(11))
                .contains("provider=east", "example.12 (LONG)", "failures=1 batchSize=1");
        assertThat(summaries.getLast())
                .contains("provider=west", "example.12 (LONG)", "failures=1 batchSize=1");
        assertThat(messages(CONTRIBUTORS, Level.DEBUG))
                .hasSize(16)
                .filteredOn(message -> message.contains("example.11 (LONG)"))
                .hasSize(2);
    }

    @Test
    void successfulContributionsProduceOnlySelectionCounts() {
        var destination = exampleDestinationBuilder()
                .addSpanContributor(new OtlpSpanContributor() {
                })
                .build();
        try (var pipeline = new OtlpSpanExportPipeline("example", destination, new RecordingSpanExporter())) {
            pipeline.export(exampleBatch());
        }

        assertThat(logs.getQueue())
                .hasSize(1);
        assertThat(messages(FILTER, Level.DEBUG))
                .containsExactly("Selected 1 of 5 spans for example with span filter AI_ONLY");
    }

    private List<String> warnings() {
        return messages(CONTRIBUTORS, Level.WARN);
    }

    private List<String> messages(String category, Level level) {
        var formatter = new PatternFormatter("%s");
        return Arrays.stream(logs.getQueue())
                .filter(record -> category.equals(record.getLoggerName()))
                .filter(record -> record.getLevel().intValue() == level.intValue())
                .map(formatter::format)
                .toList();
    }

    private static List<SpanData> numberedSpans(IntStream numbers) {
        var names = numbers.mapToObj(Integer::toString)
                .toList();
        return RecordingSpanExporter.recordSpans(tracer -> {
            for (var name : names) {
                tracer.spanBuilder(name)
                        .startSpan()
                        .end();
            }
        });
    }

    private static final class DistinctFailures implements OtlpSpanContributor {
        @Override
        public void contribute(SpanData span, AttributesBuilder attributes) {
            var key = AttributeKey.longKey("example.%s".formatted(span.getName()));
            throw new SpanContributionException(key, "Invalid count", new NumberFormatException("secret credential"));
        }
    }
}
