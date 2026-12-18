package io.quarkiverse.aitelemetry.core.otel;

import static io.opentelemetry.semconv.incubating.GenAiIncubatingAttributes.GEN_AI_CONVERSATION_ID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

import io.opentelemetry.api.baggage.Baggage;
import io.opentelemetry.context.Context;
import io.opentelemetry.sdk.trace.ReadWriteSpan;
import io.opentelemetry.sdk.trace.SpanProcessor;

class ConversationIdProcessorTests {
    private final ReadWriteSpan span = mock(ReadWriteSpan.class);

    @Test
    void copiesOnlyTheSuppliedParentIdAtStart() {
        try (var processor = new ConversationIdProcessor();
                var ignored = withConversationId("current").makeCurrent()) {
            processor.onStart(withConversationId("parent"), span);
            processor.onEnd(span);
            assertThat(processor)
                    .returns(true, SpanProcessor::isStartRequired)
                    .returns(false, SpanProcessor::isEndRequired);
            verify(span)
                    .setAttribute(GEN_AI_CONVERSATION_ID, "parent");
        }
    }

    @Test
    void preservesTheSpanBuilderIdWhenBaggageDiffers() {
        when(span.getAttribute(GEN_AI_CONVERSATION_ID))
                .thenReturn("explicit");
        try (var processor = new ConversationIdProcessor()) {
            processor.onStart(withConversationId("parent"), span);
            verify(span, never())
                    .setAttribute(eq(GEN_AI_CONVERSATION_ID), anyString());
        }
    }

    @Test
    void ignoresCurrentBaggageWhenTheParentHasNoId() {
        try (var processor = new ConversationIdProcessor();
                var ignored = withConversationId("current").makeCurrent()) {
            processor.onStart(Context.root(), span);
            verify(span, never())
                    .setAttribute(eq(GEN_AI_CONVERSATION_ID), anyString());
        }
    }

    private static Context withConversationId(String id) {
        return Baggage.builder()
                .put(GEN_AI_CONVERSATION_ID.getKey(), id)
                .build()
                .storeInContext(Context.root());
    }
}
