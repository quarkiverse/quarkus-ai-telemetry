package io.quarkiverse.aitelemetry.core.otel;

import static io.opentelemetry.semconv.incubating.GenAiIncubatingAttributes.GEN_AI_COMPLETION;
import static io.opentelemetry.semconv.incubating.GenAiIncubatingAttributes.GEN_AI_PROMPT;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.api.common.KeyValue;
import io.opentelemetry.api.common.Value;
import io.opentelemetry.semconv.HttpAttributes;

class GenAiMessageAttributesTests {
    private static final AttributeKey<Value<?>> INPUT_MESSAGES = AttributeKey.valueKey("gen_ai.input.messages");
    private static final AttributeKey<Value<?>> OUTPUT_MESSAGES = AttributeKey.valueKey("gen_ai.output.messages");
    private static final AttributeKey<Value<?>> SYSTEM_INSTRUCTIONS = AttributeKey.valueKey("gen_ai.system_instructions");

    @Test
    void preservesStructuredInputMessages() {
        var messages = userMessages("What is Quarkus?");
        var attributes = Attributes.of(INPUT_MESSAGES, messages);

        assertThat(GenAiMessageAttributes.resolveInput(attributes))
                .hasValue(messages);
        assertThat(GenAiMessageAttributes.resolveOutput(attributes))
                .isEmpty();
    }

    @Test
    void preservesStructuredOutputMessages() {
        var messages = message("assistant", "Quarkus is a Java framework.");
        var attributes = Attributes.of(OUTPUT_MESSAGES, messages);

        assertThat(GenAiMessageAttributes.resolveOutput(attributes))
                .hasValue(messages);
        assertThat(GenAiMessageAttributes.resolveInput(attributes))
                .isEmpty();
    }

    @Test
    void prependsSystemInstructionsToInputHistoryInOrder() {
        var user = message("user", "What is Quarkus?");
        var assistant = message("assistant", "A Java framework.");
        var attributes = Attributes.builder()
                .put(INPUT_MESSAGES, Value.of(user, assistant))
                .put(SYSTEM_INSTRUCTIONS, Value.of(textPart("Be concise.")))
                .build();

        assertThat(GenAiMessageAttributes.resolveInput(attributes))
                .hasValue(Value.of(message("system", "Be concise."), user, assistant));
    }

    @Test
    void resolvesSystemInstructionsWithoutInputHistory() {
        var attributes = Attributes.of(SYSTEM_INSTRUCTIONS, Value.of(textPart("Be concise.")));

        assertThat(GenAiMessageAttributes.resolveInput(attributes))
                .hasValue(Value.of(message("system", "Be concise.")));
        assertThat(GenAiMessageAttributes.resolveOutput(attributes))
                .isEmpty();
    }

    @Test
    void preservesExistingSystemMessageAnywhereInHistory() {
        var messages = Value.of(message("user", "Hello"), message("system", "Already here."));
        var attributes = Attributes.builder()
                .put(INPUT_MESSAGES, messages)
                .put(SYSTEM_INSTRUCTIONS, Value.of(textPart("Be concise.")))
                .build();

        assertThat(GenAiMessageAttributes.resolveInput(attributes))
                .hasValue(messages);
    }

    @Test
    void wrapsNonArrayInstructionsInPartsBeforeConsideringLegacyPrompt() {
        var attributes = Attributes.builder()
                .put(SYSTEM_INSTRUCTIONS, textPart("Be concise."))
                .put(GEN_AI_PROMPT, "legacy prompt")
                .build();

        assertThat(GenAiMessageAttributes.resolveInput(attributes))
                .hasValue(Value.of(message("system", "Be concise.")));
    }

    @Test
    void preservesStringInstructionsFromBuilderAttributesAsOnePart() {
        var instructions = """
                [ { "type": "text", "content": "Be concise." } ]""";
        var attributes = Attributes.builder()
                .put(AttributeKey.stringKey("gen_ai.system_instructions"), instructions)
                .put(GEN_AI_PROMPT, "legacy prompt")
                .build();
        var part = Value.of(instructions);
        var system = Value.of(
                KeyValue.of("role", Value.of("system")),
                KeyValue.of("parts", Value.of(List.of(part))));

        assertThat(GenAiMessageAttributes.resolveInput(attributes))
                .hasValue(Value.of(system));
    }

    @Test
    void preservesNonArrayInputWithSeparateSystemInstructions() {
        var input = message("user", "Hello");
        var attributes = Attributes.builder()
                .put(INPUT_MESSAGES, input)
                .put(SYSTEM_INSTRUCTIONS, Value.of(textPart("Be concise.")))
                .build();

        assertThat(GenAiMessageAttributes.resolveInput(attributes))
                .hasValue(input);
    }

    @Test
    void preservesStringMessagesVerbatimOnBothSides() {
        var input = """
                  [ { "role": "user", "parts": [ { "type": "text", "content": "Hello" } ] } ]
                """;
        var output = """
                  [ { "role": "assistant", "parts": [ { "type": "text", "content": "Hi" } ] } ]
                """;
        var attributes = Attributes.builder()
                .put(AttributeKey.stringKey("gen_ai.input.messages"), input)
                .put(AttributeKey.stringKey("gen_ai.output.messages"), output)
                .put(GEN_AI_PROMPT, "legacy prompt")
                .put(GEN_AI_COMPLETION, "legacy completion")
                .build();

        assertThat(GenAiMessageAttributes.resolveInput(attributes))
                .hasValue(Value.of(input));
        assertThat(GenAiMessageAttributes.resolveOutput(attributes))
                .hasValue(Value.of(output));
    }

    @Test
    void preservesStringInputFromBuilderAttributesWithStructuredInstructions() {
        var input = """
                [ { "role": "user", "parts": [] } ]""";
        var attributes = Attributes.builder()
                .put(AttributeKey.stringKey("gen_ai.input.messages"), input)
                .put(SYSTEM_INSTRUCTIONS, Value.of(textPart("Be concise.")))
                .build();

        assertThat(GenAiMessageAttributes.resolveInput(attributes))
                .hasValue(Value.of(input));
    }

    @Test
    void resolvesLegacyPromptAndCompletionTogether() {
        var attributes = Attributes.builder()
                .put(GEN_AI_PROMPT, "What is Quarkus?")
                .put(GEN_AI_COMPLETION, "Quarkus is a Java framework.")
                .build();

        assertThat(GenAiMessageAttributes.resolveInput(attributes))
                .hasValue(Value.of("What is Quarkus?"));
        assertThat(GenAiMessageAttributes.resolveOutput(attributes))
                .hasValue(Value.of("Quarkus is a Java framework."));
    }

    @Test
    void resolvesLegacyPromptWithoutCompletion() {
        var attributes = Attributes.of(GEN_AI_PROMPT, "What is Quarkus?");

        assertThat(GenAiMessageAttributes.resolveInput(attributes))
                .hasValue(Value.of("What is Quarkus?"));
        assertThat(GenAiMessageAttributes.resolveOutput(attributes))
                .isEmpty();
    }

    @Test
    void resolvesLegacyCompletionWithoutPrompt() {
        var attributes = Attributes.of(GEN_AI_COMPLETION, "Quarkus is a Java framework.");

        assertThat(GenAiMessageAttributes.resolveInput(attributes))
                .isEmpty();
        assertThat(GenAiMessageAttributes.resolveOutput(attributes))
                .hasValue(Value.of("Quarkus is a Java framework."));
    }

    @Test
    void resolvesLegacyCompletionAlongsideModernInput() {
        var input = userMessages("Hello");
        var attributes = Attributes.builder()
                .put(INPUT_MESSAGES, input)
                .put(GEN_AI_COMPLETION, "Hi")
                .build();

        assertThat(GenAiMessageAttributes.resolveInput(attributes))
                .hasValue(input);
        assertThat(GenAiMessageAttributes.resolveOutput(attributes))
                .hasValue(Value.of("Hi"));
    }

    @Test
    void resolvesLegacyPromptAlongsideModernOutput() {
        var output = message("assistant", "Hi");
        var attributes = Attributes.builder()
                .put(GEN_AI_PROMPT, "Hello")
                .put(OUTPUT_MESSAGES, output)
                .build();

        assertThat(GenAiMessageAttributes.resolveInput(attributes))
                .hasValue(Value.of("Hello"));
        assertThat(GenAiMessageAttributes.resolveOutput(attributes))
                .hasValue(output);
    }

    @Test
    void prefersStructuredMessagesOverLegacyAttributes() {
        var input = userMessages("Hello");
        var output = message("assistant", "Hi");
        var attributes = Attributes.builder()
                .put(INPUT_MESSAGES, input)
                .put(OUTPUT_MESSAGES, output)
                .put(GEN_AI_PROMPT, "legacy prompt")
                .put(GEN_AI_COMPLETION, "legacy completion")
                .build();

        assertThat(GenAiMessageAttributes.resolveInput(attributes))
                .hasValue(input);
        assertThat(GenAiMessageAttributes.resolveOutput(attributes))
                .hasValue(output);
    }

    @Test
    void returnsEmptyForUnrelatedAttributes() {
        var attributes = Attributes.of(HttpAttributes.HTTP_REQUEST_METHOD, "GET");

        assertThat(GenAiMessageAttributes.resolveInput(attributes))
                .isEmpty();
        assertThat(GenAiMessageAttributes.resolveOutput(attributes))
                .isEmpty();
    }

    private static Value<?> userMessages(String text) {
        return Value.of(List.of(message("user", text)));
    }

    private static Value<?> message(String role, String text) {
        return Value.of(
                KeyValue.of("role", Value.of(role)),
                KeyValue.of("parts", Value.of(List.of(textPart(text)))));
    }

    private static Value<?> textPart(String text) {
        return Value.of(
                KeyValue.of("type", Value.of("text")),
                KeyValue.of("content", Value.of(text)));
    }
}
