package io.quarkiverse.aitelemetry.langfuse.otel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collection;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.api.trace.SpanContext;
import io.opentelemetry.sdk.common.CompletableResultCode;
import io.opentelemetry.sdk.trace.data.SpanData;
import io.opentelemetry.sdk.trace.export.SpanExporter;
import io.opentelemetry.semconv.incubating.GenAiIncubatingAttributes;
import io.quarkiverse.aitelemetry.langfuse.config.LangfuseConfig;

class FilteringAISpanExporterTests {
    private final ArgumentCaptor<Collection<SpanData>> exportedSpans = ArgumentCaptor.captor();
    private SpanExporter delegate;
    private FilteringAISpanExporter exporter;

    @BeforeEach
    void setUp() {
        this.delegate = mock(SpanExporter.class);
        when(this.delegate.export(any())).thenReturn(CompletableResultCode.ofSuccess());
        this.exporter = new FilteringAISpanExporter(this.delegate);
    }

    @Test
    void keepsSpanWithLangfuseObservationTypeAndItsAncestors() {
        var root = span("root", "1", "0", Attributes.empty());
        var chain = span("chain", "2", "1", Attributes.of(AttributeKey.stringKey("langfuse.observation.type"), "chain"));
        var unrelated = span("http", "3", "1", Attributes.empty());

        this.exporter.export(List.of(root, chain, unrelated));

        verify(this.delegate).export(this.exportedSpans.capture());
        assertThat(exportedSpanIds())
                .containsExactly("1", "2");
    }

    @Test
    void propagatesDelegateFailureForSpanWithLangfuseObservationLevel() {
        var span = span("obs", "1", "0", Attributes.of(AttributeKey.stringKey("langfuse.observation.level"), "WARNING"));
        var failure = CompletableResultCode.ofFailure();
        when(this.delegate.export(any())).thenReturn(failure);

        var result = this.exporter.export(List.of(span));

        assertThat(result)
                .isSameAs(failure);
        verify(this.delegate).export(this.exportedSpans.capture());
        assertThat(exportedSpanIds())
                .containsExactly("1");
    }

    @Test
    void retainsEnrichedAncestorsAndDropsUnrelatedEnvironmentOnlySpans() {
        var config = mock(LangfuseConfig.class);
        when(config.environment()).thenReturn("test-env");
        var enrichingExporter = new LangfuseAttributeEnrichingSpanExporter(this.exporter, config);
        var root = span("request", "1", "0", Attributes.empty());
        var chat = span("chat", "2", "1", Attributes.of(GenAiIncubatingAttributes.GEN_AI_OPERATION_NAME, "chat"));
        var unrelated = span("database", "3", "1", Attributes.empty());

        enrichingExporter.export(List.of(root, chat, unrelated));

        verify(this.delegate).export(this.exportedSpans.capture());
        assertThat(exportedSpanIds())
                .containsExactly("1", "2");
        assertThat(this.exportedSpans.getValue())
                .extracting(SpanData::getAttributes)
                .extracting(attributes -> attributes.get(LangfuseAttributeEnrichingSpanExporter.LANGFUSE_ENVIRONMENT))
                .containsOnly("test-env");
    }

    @Test
    void succeedsWithoutDelegatingAnEmptyBatch() {
        var result = this.exporter.export(List.of());

        assertThat(result.isSuccess())
                .isTrue();
        verify(this.delegate, never()).export(any());
    }

    @Test
    void dropsSpanWithOnlyNonObservationLangfuseAttribute() {
        var span = span("http", "1", "0", Attributes.of(AttributeKey.stringKey("langfuse.environment"), "test"));

        var result = this.exporter.export(List.of(span));

        assertThat(result.isSuccess())
                .isTrue();
        verify(this.delegate, never()).export(any());
    }

    private List<String> exportedSpanIds() {
        return this.exportedSpans.getValue()
                .stream()
                .map(SpanData::getSpanId)
                .toList();
    }

    private static SpanData span(String name, String spanId, String parentSpanId, Attributes attributes) {
        var context = spanContext(spanId);
        var parentContext = spanContext(parentSpanId);
        var span = mock(SpanData.class, CALLS_REAL_METHODS);
        when(span.getName()).thenReturn(name);
        when(span.getSpanContext()).thenReturn(context);
        when(span.getParentSpanContext()).thenReturn(parentContext);
        when(span.getAttributes()).thenReturn(attributes);

        return span;
    }

    private static SpanContext spanContext(String spanId) {
        var context = mock(SpanContext.class);
        when(context.getTraceId()).thenReturn("trace");
        when(context.getSpanId()).thenReturn(spanId);
        return context;
    }
}
