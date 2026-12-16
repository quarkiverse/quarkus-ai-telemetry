package io.quarkiverse.aitelemetry.core.otel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;

import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.sdk.trace.data.SpanData;

class AiSpanFilterTests {
    private static final AttributeKey<String> GEN_AI_CONVERSATION_ID = AttributeKey.stringKey("gen_ai.conversation.id");
    private static final AttributeKey<String> GEN_AI_OPERATION_NAME = AttributeKey.stringKey("gen_ai.operation.name");
    private static final AttributeKey<String> OBSERVATION_TYPE = AttributeKey.stringKey("example.observation.type");

    @Test
    void recognizesGenAiAttributesRegardlessOfValueType() {
        var usage = Attributes.of(AttributeKey.longKey("gen_ai.usage.input_tokens"), 42L);

        assertThat(AiSpanFilter.isGenAiSpan(span("trace", "1", "0", usage)))
                .isTrue();
    }

    @Test
    void excludesConversationIdAloneRegardlessOfCase() {
        var conversation = span("trace", "1", "0", Attributes.of(GEN_AI_CONVERSATION_ID, "abc"));
        var mixedCase = span("trace", "2", "0", Attributes.of(AttributeKey.stringKey("gen_ai.Conversation.ID"), "abc"));

        assertThat(AiSpanFilter.filterWithAncestors(List.of(conversation, mixedCase)))
                .isEmpty();
    }

    @Test
    void recognizesGenAiSpansThatAlsoCarryAConversationId() {
        var attributes = Attributes.of(GEN_AI_CONVERSATION_ID, "abc", GEN_AI_OPERATION_NAME, "chat");
        var chat = span("trace", "1", "0", attributes);

        assertThat(AiSpanFilter.filterWithAncestors(List.of(chat)))
                .containsExactly(chat);
    }

    @Test
    void includesProviderMatchesAlongsideGenAiSpans() {
        var root = span("trace", "1", "0", Attributes.empty());
        var observation = span("trace", "2", "1", Attributes.of(OBSERVATION_TYPE, "chain"));
        var chat = span("trace", "3", "0", genAiAttributes());
        var unrelated = span("trace", "4", "1", Attributes.of(OBSERVATION_TYPE, "other"));
        var batch = List.of(root, observation, chat, unrelated);

        assertThat(AiSpanFilter.filterWithAncestors(batch))
                .containsExactly(chat);
        assertThat(AiSpanFilter.filterWithAncestors(batch, AiSpanFilterTests::isChainObservation))
                .containsExactly(root, observation, chat);
    }

    @Test
    void includesProviderMatchEvenWhenConversationIdIsTheOnlyGenAiAttribute() {
        var attributes = Attributes.of(GEN_AI_CONVERSATION_ID, "abc", OBSERVATION_TYPE, "chain");
        var observation = span("trace", "1", "0", attributes);

        assertThat(AiSpanFilter.filterWithAncestors(List.of(observation), AiSpanFilterTests::isChainObservation))
                .containsExactly(observation);
    }

    @Test
    void returnsNoSpansForAnEmptyBatch() {
        assertThat(AiSpanFilter.filterWithAncestors(List.of()))
                .isEmpty();
    }

    @Test
    void excludesSpansWithoutTheExactGenAiPrefix() {
        var root = span("trace", "1", "0", Attributes.empty());
        var uppercase = span("trace", "2", "1", Attributes.of(AttributeKey.stringKey("GEN_AI.operation.name"), "chat"));
        var missingDot = span("trace", "3", "1", Attributes.of(AttributeKey.stringKey("gen_ai_operation"), "chat"));

        assertThat(AiSpanFilter.filterWithAncestors(List.of(root, uppercase, missingDot)))
                .isEmpty();
    }

    @Test
    void includesSharedAncestorsOnlyOnce() {
        var root = span("trace", "1", "0", Attributes.empty());
        var parent = span("trace", "2", "1", Attributes.empty());
        var first = span("trace", "3", "2", genAiAttributes());
        var second = span("trace", "4", "2", genAiAttributes());
        var unrelated = span("trace", "5", "1", Attributes.empty());

        assertThat(AiSpanFilter.filterWithAncestors(List.of(root, parent, first, second, unrelated)))
                .containsExactly(root, parent, first, second);
    }

    @Test
    void preservesBatchOrderWhenAncestorsFollowTheirChildren() {
        var root = span("trace", "1", "0", Attributes.empty());
        var parent = span("trace", "2", "1", Attributes.empty());
        var chat = span("trace", "3", "2", genAiAttributes());

        assertThat(AiSpanFilter.filterWithAncestors(List.of(chat, root, parent)))
                .containsExactly(chat, root, parent)
                .isUnmodifiable();
    }

    @Test
    void includesMatchingAncestorsOnlyOnce() {
        var root = span("trace", "1", "0", Attributes.empty());
        var parent = span("trace", "2", "1", genAiAttributes());
        var child = span("trace", "3", "2", genAiAttributes());

        assertThat(AiSpanFilter.filterWithAncestors(List.of(child, parent, root)))
                .containsExactly(child, parent, root);
    }

    @Test
    void includesOnlyTheFirstOccurrenceOfARepeatedSpan() {
        var chat = span("trace", "1", "0", genAiAttributes());
        var duplicate = span("trace", "1", "0", genAiAttributes());

        assertThat(AiSpanFilter.filterWithAncestors(List.of(chat, duplicate)))
                .containsExactly(chat);
    }

    @Test
    void stopsAtTheMissingParentWithoutReusingAnEarlierBatch() {
        var root = span("trace", "1", "0", Attributes.empty());
        var parent = span("trace", "2", "1", Attributes.empty());
        var chat = span("trace", "3", "2", genAiAttributes());

        assertThat(AiSpanFilter.filterWithAncestors(List.of(root, parent, chat)))
                .containsExactly(root, parent, chat);
        assertThat(AiSpanFilter.filterWithAncestors(List.of(parent, chat)))
                .containsExactly(parent, chat);
    }

    @Test
    void visitsEachSpanInAParentCycleOnce() {
        var first = span("trace", "1", "2", genAiAttributes());
        var second = span("trace", "2", "1", Attributes.empty());

        assertThat(AiSpanFilter.filterWithAncestors(List.of(first, second)))
                .containsExactly(first, second);
    }

    @Test
    void followsParentsOnlyWithinTheMatchingTraceWhenSpanIdsRepeat() {
        var unrelated = span("other", "1", "0", Attributes.empty());
        var otherParent = span("other", "3", "0", Attributes.empty());
        var root = span("trace", "1", "0", Attributes.empty());
        var chat = span("trace", "2", "1", genAiAttributes());
        var orphan = span("third", "2", "3", genAiAttributes());

        assertThat(AiSpanFilter.filterWithAncestors(List.of(unrelated, root, chat, otherParent, orphan)))
                .containsExactly(root, chat, orphan);
    }

    private static boolean isChainObservation(SpanData span) {
        return "chain".equals(span.getAttributes()
                .get(OBSERVATION_TYPE));
    }

    private static Attributes genAiAttributes() {
        return Attributes.of(GEN_AI_OPERATION_NAME, "chat");
    }

    private static SpanData span(String traceId, String spanId, String parentSpanId, Attributes attributes) {
        var span = mock(SpanData.class);
        when(span.getTraceId()).thenReturn(traceId);
        when(span.getSpanId()).thenReturn(spanId);
        when(span.getParentSpanId()).thenReturn(parentSpanId);
        when(span.getAttributes()).thenReturn(attributes);
        return span;
    }
}
