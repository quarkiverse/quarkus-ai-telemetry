package io.quarkiverse.aitelemetry.langfuse.otel;

import java.util.Set;

import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.api.common.AttributesBuilder;
import io.opentelemetry.api.common.Value;
import io.opentelemetry.sdk.trace.data.SpanData;
import io.quarkiverse.aitelemetry.core.otel.GenAiMessageAttributes;
import io.quarkiverse.aitelemetry.core.otel.OtlpSpanContributor;

record LangfuseSpanContributor(String environment) implements OtlpSpanContributor {
    static final AttributeKey<String> LANGFUSE_ENVIRONMENT = AttributeKey.stringKey("langfuse.environment");
    static final AttributeKey<String> LANGFUSE_TRACE_INPUT = AttributeKey.stringKey("langfuse.trace.input");
    static final AttributeKey<String> LANGFUSE_TRACE_OUTPUT = AttributeKey.stringKey("langfuse.trace.output");

    @Override
    public Set<AttributeKey<?>> declaredAttributeKeys() {
        return Set.of(LANGFUSE_ENVIRONMENT, LANGFUSE_TRACE_INPUT, LANGFUSE_TRACE_OUTPUT);
    }

    @Override
    public void contribute(SpanData span, AttributesBuilder attributes) {
        attributes.put(LANGFUSE_ENVIRONMENT, environment);
        var original = span.getAttributes();
        GenAiMessageAttributes.resolveInput(original)
                .map(Value::asString)
                .ifPresent(input -> attributes.put(LANGFUSE_TRACE_INPUT, input));
        GenAiMessageAttributes.resolveOutput(original)
                .map(Value::asString)
                .ifPresent(output -> attributes.put(LANGFUSE_TRACE_OUTPUT, output));
    }

    @Override
    public boolean matchesAdditionalSpan(SpanData span) {
        return span.getAttributes()
                .asMap()
                .keySet()
                .stream()
                .map(AttributeKey::getKey)
                .anyMatch(key -> key.startsWith("langfuse.observation."));
    }
}
