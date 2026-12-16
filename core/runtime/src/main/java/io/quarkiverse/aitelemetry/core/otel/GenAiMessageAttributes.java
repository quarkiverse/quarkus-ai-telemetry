package io.quarkiverse.aitelemetry.core.otel;

import static io.opentelemetry.semconv.incubating.GenAiIncubatingAttributes.GEN_AI_COMPLETION;
import static io.opentelemetry.semconv.incubating.GenAiIncubatingAttributes.GEN_AI_PROMPT;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.api.common.KeyValue;
import io.opentelemetry.api.common.Value;
import io.opentelemetry.api.common.ValueType;

/**
 * Resolves GenAI input and output independently from OpenTelemetry span attributes.
 * Providers receive structured values or verbatim strings and decide how to render them.
 * <p>
 * Pass the original span attributes directly. Rebuilding them can change whether a string
 * attribute is visible through an {@link AttributeKey#valueKey(String)} lookup.
 */
public final class GenAiMessageAttributes {
    // OpenTelemetry's Java semantic conventions omit constants for these attributes of type "any".
    private static final AttributeKey<Value<?>> INPUT_MESSAGES = AttributeKey.valueKey("gen_ai.input.messages");
    private static final AttributeKey<Value<?>> OUTPUT_MESSAGES = AttributeKey.valueKey("gen_ai.output.messages");
    private static final AttributeKey<Value<?>> SYSTEM_INSTRUCTIONS = AttributeKey.valueKey("gen_ai.system_instructions");
    private static final AttributeKey<String> INPUT_MESSAGES_STRING = AttributeKey.stringKey(INPUT_MESSAGES.getKey());
    private static final AttributeKey<String> OUTPUT_MESSAGES_STRING = AttributeKey.stringKey(OUTPUT_MESSAGES.getKey());

    private static final String ROLE = "role";
    private static final String PARTS = "parts";
    private static final Value<String> SYSTEM = Value.of("system");

    private GenAiMessageAttributes() {
    }

    /**
     * Reads {@code gen_ai.input.messages} and {@code gen_ai.system_instructions} with
     * {@link AttributeKey#valueKey(String)} first. Instructions form the {@code parts} array of a
     * system message, with non-array instructions wrapped as a single part. The resolver prepends
     * this message to an input array unless it already contains a system message. Non-array input,
     * including a JSON string, passes through unchanged.
     * <p>
     * If only instructions are visible through the value lookups, the result contains just the
     * system message. Only when both lookups miss does the resolver try the string input attribute
     * and then the legacy {@code gen_ai.prompt}.
     *
     * @param attributes the original span attributes
     * @return the resolved input, or an empty optional if no input is available
     */
    public static Optional<Value<?>> resolveInput(Attributes attributes) {
        var messages = Optional.ofNullable(attributes.get(INPUT_MESSAGES));
        var instructions = Optional.ofNullable(attributes.get(SYSTEM_INSTRUCTIONS));

        return messages
                .filter(history -> history.getType() == ValueType.ARRAY)
                .<Value<?>> flatMap(history -> instructions
                        .map(system -> prependSystemMessageIfMissing(history, system)))
                .or(() -> messages)
                .or(() -> instructions.map(system -> Value.of(systemMessage(system))))
                .or(() -> resolveStringMessages(attributes, INPUT_MESSAGES_STRING, GEN_AI_PROMPT));
    }

    /**
     * Reads {@code gen_ai.output.messages} first as a value and then as a string, falling back
     * to the legacy {@code gen_ai.completion}.
     *
     * @param attributes the original span attributes
     * @return the resolved output, or an empty optional if no output is available
     */
    public static Optional<Value<?>> resolveOutput(Attributes attributes) {
        return Optional.<Value<?>> ofNullable(attributes.get(OUTPUT_MESSAGES))
                .or(() -> resolveStringMessages(attributes, OUTPUT_MESSAGES_STRING, GEN_AI_COMPLETION));
    }

    private static Optional<Value<?>> resolveStringMessages(Attributes attributes, AttributeKey<String> messages,
            AttributeKey<String> legacy) {
        return Optional.ofNullable(attributes.get(messages))
                .or(() -> Optional.ofNullable(attributes.get(legacy)))
                .map(Value::of);
    }

    @SuppressWarnings("unchecked")
    private static Value<?> prependSystemMessageIfMissing(Value<?> input, Value<?> instructions) {
        var messages = (List<Value<?>>) input.getValue();
        var hasSystemMessage = messages.stream()
                .filter(message -> message.getType() == ValueType.KEY_VALUE_LIST)
                .anyMatch(GenAiMessageAttributes::isSystemMessage);

        return hasSystemMessage ? input
                : Value.of(Stream.concat(Stream.of(systemMessage(instructions)), messages.stream()).toList());
    }

    private static Value<?> systemMessage(Value<?> instructions) {
        var parts = (instructions.getType() == ValueType.ARRAY) ? instructions : Value.of(instructions);
        return Value.of(KeyValue.of(ROLE, SYSTEM), KeyValue.of(PARTS, parts));
    }

    @SuppressWarnings("unchecked")
    private static boolean isSystemMessage(Value<?> message) {
        return ((List<KeyValue>) message.getValue()).stream()
                .filter(field -> ROLE.equals(field.getKey()))
                .anyMatch(field -> SYSTEM.equals(field.getValue()));
    }
}
