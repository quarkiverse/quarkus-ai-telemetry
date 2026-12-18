package io.quarkiverse.aitelemetry.core.otel;

import static io.opentelemetry.semconv.incubating.GenAiIncubatingAttributes.GEN_AI_CONVERSATION_ID;

import java.util.Optional;

import io.opentelemetry.api.baggage.Baggage;
import io.opentelemetry.context.Context;
import io.opentelemetry.sdk.trace.ReadWriteSpan;
import io.opentelemetry.sdk.trace.ReadableSpan;
import io.opentelemetry.sdk.trace.SpanProcessor;

final class ConversationIdProcessor implements SpanProcessor {
    @Override
    public void onStart(Context parentContext, ReadWriteSpan span) {
        if (span.getAttribute(GEN_AI_CONVERSATION_ID) == null) {
            var baggage = Baggage.fromContext(parentContext);
            Optional.ofNullable(baggage.getEntryValue(GEN_AI_CONVERSATION_ID.getKey()))
                    .ifPresent(id -> span.setAttribute(GEN_AI_CONVERSATION_ID, id));
        }
    }

    @Override
    public boolean isStartRequired() {
        return true;
    }

    @Override
    public void onEnd(ReadableSpan span) {
    }

    @Override
    public boolean isEndRequired() {
        return false;
    }
}
