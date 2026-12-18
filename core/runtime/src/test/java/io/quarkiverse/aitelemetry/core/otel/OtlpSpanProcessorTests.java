package io.quarkiverse.aitelemetry.core.otel;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Duration;

import org.junit.jupiter.api.Test;

import io.opentelemetry.context.Context;
import io.opentelemetry.sdk.common.CompletableResultCode;
import io.opentelemetry.sdk.trace.ReadWriteSpan;
import io.opentelemetry.sdk.trace.SdkTracerProvider;
import io.opentelemetry.sdk.trace.SpanProcessor;
import io.opentelemetry.sdk.trace.data.SpanData;
import io.opentelemetry.sdk.trace.export.BatchSpanProcessor;
import io.opentelemetry.sdk.trace.export.SpanExporter;

class OtlpSpanProcessorTests {
    @Test
    void flushesACompletedSpanBeforeShutdown() {
        var exporter = new RecordingSpanExporter();
        try (var provider = createTracerProvider(exporter)) {
            provider.get("example")
                    .spanBuilder("chat")
                    .startSpan()
                    .end();

            assertThat(exporter.exportedBatches())
                    .isEmpty();
            assertThat(provider.forceFlush()
                    .join(10, SECONDS))
                    .returns(true, CompletableResultCode::isSuccess);
            assertThat(exporter.exportedSpans())
                    .extracting(SpanData::getName)
                    .containsExactly("chat");
            assertThat(exporter.shutdownCount())
                    .isZero();
        }

        assertThat(exporter.shutdownCount())
                .isOne();
    }

    @Test
    void flushesMultipleSpansInOneBatchInCompletionOrder() {
        var exporter = new RecordingSpanExporter();
        try (var provider = createTracerProvider(exporter)) {
            var tracer = provider.get("example");
            var first = tracer.spanBuilder("first")
                    .startSpan();
            tracer.spanBuilder("second")
                    .startSpan()
                    .end();
            first.end();

            assertThat(provider.forceFlush()
                    .join(10, SECONDS))
                    .returns(true, CompletableResultCode::isSuccess);
            assertThat(exporter.exportedBatches())
                    .singleElement()
                    .satisfies(batch -> assertThat(batch)
                            .extracting(SpanData::getName)
                            .containsExactly("second", "first"));
        }
    }

    @Test
    void drainsQueuedSpansOnShutdownWithoutAnExplicitFlush() {
        var exporter = new RecordingSpanExporter();
        try (var provider = createTracerProvider(exporter)) {
            provider.get("example")
                    .spanBuilder("queued")
                    .startSpan()
                    .end();

            assertThat(provider.shutdown()
                    .join(10, SECONDS))
                    .returns(true, CompletableResultCode::isSuccess);
            assertThat(exporter.exportedSpans())
                    .extracting(SpanData::getName)
                    .containsExactly("queued");
            assertThat(exporter.shutdownCount())
                    .isOne();
        }
    }

    @Test
    void shutsDownTheExporterOnlyOnceAcrossRepeatedShutdownAndClose() {
        var exporter = new RecordingSpanExporter();
        try (var processor = createBatchProcessor(exporter)) {
            assertThat(processor.shutdown()
                    .join(10, SECONDS))
                    .returns(true, CompletableResultCode::isSuccess);
            assertThat(processor.shutdown()
                    .join(10, SECONDS))
                    .returns(true, CompletableResultCode::isSuccess);
        }

        assertThat(exporter.shutdownCount())
                .isOne();
    }

    @Test
    void ignoresSpanStartsAndDelegatesOnlyCompletedSpans() {
        var span = mock(ReadWriteSpan.class);
        var delegate = mock(BatchSpanProcessor.class);
        when(delegate.isEndRequired())
                .thenReturn(true);
        try (var processor = new OtlpSpanProcessor("example", delegate)) {
            assertThat(processor)
                    .returns(false, SpanProcessor::isStartRequired)
                    .returns(true, SpanProcessor::isEndRequired);
            processor.onStart(Context.root(), span);
            verifyNoInteractions(span);
            verify(delegate, never())
                    .onStart(any(), any());

            processor.onEnd(span);
            verify(delegate)
                    .onEnd(span);
        }
        verify(delegate)
                .close();
    }

    @Test
    void preservesThePendingFlushResult() {
        var delegate = mock(BatchSpanProcessor.class);
        var flush = new CompletableResultCode();
        when(delegate.forceFlush())
                .thenReturn(flush);

        try (var processor = new OtlpSpanProcessor("example", delegate)) {
            var flushResult = processor.forceFlush();
            assertThat(flushResult)
                    .isSameAs(flush)
                    .returns(false, CompletableResultCode::isDone);
            flush.succeed();
            assertThat(flushResult.isSuccess())
                    .isTrue();
        }
    }

    @Test
    void preservesSdkFlushSemanticsWhenTheExporterRejectsABatch() {
        var exporter = mock(SpanExporter.class);
        when(exporter.export(any()))
                .thenReturn(CompletableResultCode.ofFailure());
        when(exporter.shutdown())
                .thenReturn(CompletableResultCode.ofSuccess());

        try (var provider = createTracerProvider(exporter)) {
            provider.get("example")
                    .spanBuilder("rejected")
                    .startSpan()
                    .end();

            assertThat(provider.forceFlush()
                    .join(10, SECONDS))
                    .returns(true, CompletableResultCode::isSuccess);
            verify(exporter)
                    .export(any());
        }
    }

    private static SdkTracerProvider createTracerProvider(SpanExporter exporter) {
        return SdkTracerProvider.builder()
                .addSpanProcessor(createBatchProcessor(exporter))
                .build();
    }

    private static OtlpSpanProcessor createBatchProcessor(SpanExporter exporter) {
        var batchProcessor = BatchSpanProcessor.builder(exporter)
                .setScheduleDelay(Duration.ofHours(1))
                .build();
        return new OtlpSpanProcessor("example", batchProcessor);
    }
}
