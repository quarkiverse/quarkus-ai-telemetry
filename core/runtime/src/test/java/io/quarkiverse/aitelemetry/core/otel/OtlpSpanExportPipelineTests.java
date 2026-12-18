package io.quarkiverse.aitelemetry.core.otel;

import static io.quarkiverse.aitelemetry.core.config.SpanFilterType.AI_ONLY;
import static io.quarkiverse.aitelemetry.core.config.SpanFilterType.ALL;
import static io.quarkiverse.aitelemetry.core.otel.OtlpDestinationTests.exampleDestinationBuilder;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.api.common.AttributesBuilder;
import io.opentelemetry.context.Context;
import io.opentelemetry.sdk.common.CompletableResultCode;
import io.opentelemetry.sdk.trace.data.SpanData;
import io.opentelemetry.sdk.trace.export.SpanExporter;
import io.quarkiverse.aitelemetry.core.config.SpanFilterType;

class OtlpSpanExportPipelineTests {
    private static final AttributeKey<String> MARKER = AttributeKey.stringKey("example.marker");

    @ParameterizedTest
    @EnumSource(SpanFilterType.class)
    void preservesEndedSpanMetadataWhenEnriching(SpanFilterType filter) {
        var original = exampleBatch().getFirst();
        var destination = exampleDestinationBuilder(filter)
                .addSpanContributors(new Marker(MARKER, "changed"), new Marker(AttributeKey.stringKey("extra"), "new"))
                .addSpanContributor(new MatchesMarker(MARKER, "changed"))
                .build();

        var enriched = exportSingleSpan(original, destination);

        assertThat(enriched)
                .isNotSameAs(original)
                .returns(original.getSpanContext(), SpanData::getSpanContext)
                .returns(original.getParentSpanContext(), SpanData::getParentSpanContext)
                .returns(original.getName(), SpanData::getName)
                .returns(original.getStartEpochNanos(), SpanData::getStartEpochNanos)
                .returns(original.getEndEpochNanos(), SpanData::getEndEpochNanos)
                .returns(original.getResource(), SpanData::getResource)
                .returns(original.getEvents(), SpanData::getEvents)
                .returns(original.getInstrumentationScopeInfo(), SpanData::getInstrumentationScopeInfo)
                .returns(true, SpanData::hasEnded)
                .returns(2, SpanData::getTotalAttributeCount);
        assertThat(enriched.getAttributes()
                .asMap())
                .hasSize(2)
                .containsEntry(MARKER, "changed")
                .containsEntry(AttributeKey.stringKey("extra"), "new");
        assertThat(original.getAttributes()
                .asMap())
                .hasSize(1)
                .containsEntry(MARKER, "original");
    }

    @Test
    void sharesOneBuilderAcrossRegistrationsAndMatchesAfterAllWrites() {
        var original = exampleBatch().getFirst();
        var calls = new ArrayList<String>();
        var builders = new ArrayList<AttributesBuilder>();
        class Writer implements OtlpSpanContributor {
            private final String value;

            private Writer(String value) {
                this.value = value;
            }

            @Override
            public void contribute(SpanData span, AttributesBuilder attributes) {
                assertThat(span)
                        .isSameAs(original);
                calls.add(value);
                builders.add(attributes);
                attributes.put(MARKER, value);
            }
        }
        var destination = exampleDestinationBuilder()
                .addSpanContributor(new MatchesMarker(MARKER, "absent"))
                .addSpanContributor(new MatchesMarker(MARKER, "fourth"))
                .addSpanContributor(new Writer("first"))
                .addSpanContributors(List.of(new Writer("second")))
                .addSpanContributors(new Writer("third"), new Writer("fourth"))
                .build();

        var enriched = exportSingleSpan(original, destination);

        assertThat(enriched.getAttributes()
                .get(MARKER))
                .isEqualTo("fourth");
        assertThat(calls)
                .containsExactly("first", "second", "third", "fourth");
        assertThat(builders)
                .allSatisfy(builder -> assertThat(builder)
                        .isSameAs(builders.getFirst()));
    }

    @ParameterizedTest
    @ValueSource(booleans = { true, false })
    void lastWriteWinsInEitherOrderRegardlessOfDeclarations(boolean declaresMarker) {
        var original = exampleBatch().getFirst();
        var first = new OtlpSpanContributor() {
            @Override
            public Set<AttributeKey<?>> declaredAttributeKeys() {
                return declaresMarker ? Set.of(MARKER) : Set.of();
            }

            @Override
            public void contribute(SpanData span, AttributesBuilder attributes) {
                attributes.put(MARKER, "first");
            }
        };
        var second = new Marker(MARKER, "second");

        assertThat(List.of(exportSingleSpan(original, first, second), exportSingleSpan(original, second, first), original))
                .extracting(span -> span.getAttributes()
                        .get(MARKER))
                .containsExactly("second", "first", "original");
    }

    @Test
    void isolatesWritesAndAdditionalMatchesBetweenDestinations() {
        var original = exampleBatch().getFirst();
        var east = AttributeKey.stringKey("example.east");
        var west = AttributeKey.stringKey("example.west");
        var first = exampleDestinationBuilder()
                .addSpanContributors(new MatchesMarker(east, "yes"), new Marker(east, "yes"))
                .build();
        var second = exampleDestinationBuilder()
                .addSpanContributors(new MatchesMarker(west, "yes"), new Marker(west, "yes"))
                .build();

        assertThat(exportSingleSpan(original, first).getAttributes()
                .asMap())
                .containsEntry(east, "yes")
                .doesNotContainKey(west);
        assertThat(exportSingleSpan(original, second).getAttributes()
                .asMap())
                .containsEntry(west, "yes")
                .doesNotContainKey(east);
        assertThat(original.getAttributes()
                .asMap())
                .doesNotContainKeys(east, west);
        var unmatched = exampleDestinationBuilder()
                .addSpanContributors(new MatchesMarker(east, "yes"), new Marker(west, "yes"))
                .build();
        assertThat(exportBatch(unmatched, List.of(original)))
                .isEmpty();
    }

    @Test
    void keepsEnrichedMatchesAndTheirAncestorsInBatchOrderWithoutCarryingOverState() {
        var batch = exampleBatch();
        var environment = AttributeKey.stringKey("example.environment");
        var destination = exampleDestinationBuilder()
                .addSpanContributors(new Marker(environment, "test"), new MatchesMarker(MARKER, "original"))
                .build();
        var recorder = new RecordingSpanExporter();
        try (var pipeline = new OtlpSpanExportPipeline("example", destination, recorder)) {
            pipeline.export(batch);
            pipeline.export(batch.subList(1, 4));
        }

        assertThat(recorder.exportedSpans())
                .allSatisfy(span -> assertThat(span.getAttributes()
                        .get(environment))
                        .isEqualTo("test"))
                .extracting(SpanData::getName)
                .containsExactly("child", "parent", "chat");
    }

    @Test
    void skipsMatchersAndReadsDeclarationsOnlyAtConstruction() {
        var contributor = mock(OtlpSpanContributor.class);
        var destination = exampleDestinationBuilder(ALL)
                .addSpanContributor(contributor)
                .build();
        var batch = exampleBatch();

        for (var attempt = 0; attempt < 2; attempt++) {
            assertThat(exportBatch(destination, batch))
                    .extracting(SpanData::getName)
                    .containsExactly("child", "sibling", "parent", "conversation", "chat");
        }
        verify(contributor)
                .declaredAttributeKeys();
        verify(contributor, never())
                .matchesAdditionalSpan(any());
    }

    @Test
    void appliesTheCoreRuleWithoutContributorsAndPreservesTheDelegateResult() {
        var delegate = mock(SpanExporter.class);
        var pending = new CompletableResultCode();
        var batch = exampleBatch();
        when(delegate.export(List.of(batch.getLast())))
                .thenReturn(pending);
        var destination = exampleDestinationBuilder(AI_ONLY)
                .build();
        try (var pipeline = new OtlpSpanExportPipeline("example", destination, delegate)) {
            var result = pipeline.export(batch);
            assertThat(result)
                    .isSameAs(pending)
                    .returns(false, CompletableResultCode::isDone);
            var failure = new IllegalStateException("transport failure");
            pending.failExceptionally(failure);
            assertThat(result)
                    .returns(false, CompletableResultCode::isSuccess)
                    .returns(failure, CompletableResultCode::getFailureThrowable);
        }
    }

    @ParameterizedTest
    @EnumSource(SpanFilterType.class)
    void skipsTheDelegateForAnEmptyBatch(SpanFilterType filter) {
        var delegate = mock(SpanExporter.class);
        var destination = exampleDestinationBuilder(filter)
                .build();
        try (var pipeline = new OtlpSpanExportPipeline("example", destination, delegate)) {
            assertThat(pipeline.export(List.of()))
                    .returns(true, CompletableResultCode::isDone)
                    .returns(true, CompletableResultCode::isSuccess);
            verifyNoInteractions(delegate);
        }
    }

    private static SpanData exportSingleSpan(SpanData original, OtlpSpanContributor... contributors) {
        var destination = exampleDestinationBuilder(ALL)
                .addSpanContributors(contributors)
                .build();
        return exportSingleSpan(original, destination);
    }

    private static SpanData exportSingleSpan(SpanData original, OtlpDestination destination) {
        var exported = exportBatch(destination, List.of(original));
        assertThat(exported)
                .hasSize(1);
        return exported.getFirst();
    }

    private static List<SpanData> exportBatch(OtlpDestination destination, List<SpanData> spans) {
        var recorder = new RecordingSpanExporter();
        try (var pipeline = new OtlpSpanExportPipeline("example", destination, recorder)) {
            assertThat(pipeline.export(spans))
                    .returns(true, CompletableResultCode::isSuccess);
        }
        return recorder.exportedSpans();
    }

    static List<SpanData> exampleBatch() {
        return RecordingSpanExporter.recordSpans(tracer -> {
            var parent = tracer.spanBuilder("parent")
                    .setNoParent()
                    .startSpan();
            var context = Context.root()
                    .with(parent);
            tracer.spanBuilder("child")
                    .setParent(context)
                    .setAttribute(MARKER, "original")
                    .startSpan()
                    .addEvent("event")
                    .end();
            tracer.spanBuilder("sibling")
                    .setParent(context)
                    .startSpan()
                    .end();
            parent.end();
            tracer.spanBuilder("conversation")
                    .setNoParent()
                    .setAttribute("gen_ai.conversation.id", "private-id")
                    .startSpan()
                    .end();
            tracer.spanBuilder("chat")
                    .setNoParent()
                    .setAttribute("gen_ai.operation.name", "chat")
                    .startSpan()
                    .end();
        });
    }

    private record Marker(AttributeKey<String> key, String value) implements OtlpSpanContributor {
        @Override
        public void contribute(SpanData span, AttributesBuilder attributes) {
            attributes.put(key, value);
        }
    }

    private record MatchesMarker(AttributeKey<String> key, String value) implements OtlpSpanContributor {
        @Override
        public boolean matchesAdditionalSpan(SpanData span) {
            return value.equals(span.getAttributes()
                    .get(key));
        }
    }
}
