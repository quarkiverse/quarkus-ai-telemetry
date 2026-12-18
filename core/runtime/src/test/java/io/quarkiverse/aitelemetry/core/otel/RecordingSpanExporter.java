package io.quarkiverse.aitelemetry.core.otel;

import java.util.Collection;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.sdk.common.CompletableResultCode;
import io.opentelemetry.sdk.trace.SdkTracerProvider;
import io.opentelemetry.sdk.trace.data.SpanData;
import io.opentelemetry.sdk.trace.export.SimpleSpanProcessor;
import io.opentelemetry.sdk.trace.export.SpanExporter;

final class RecordingSpanExporter implements SpanExporter {
    private final ConcurrentLinkedQueue<List<SpanData>> batches = new ConcurrentLinkedQueue<>();
    private final AtomicInteger shutdownCount = new AtomicInteger();

    static List<SpanData> recordSpans(Consumer<Tracer> createSpans) {
        var recorder = new RecordingSpanExporter();
        try (var provider = SdkTracerProvider.builder()
                .addSpanProcessor(SimpleSpanProcessor.create(recorder))
                .build()) {
            createSpans.accept(provider.get("example"));
        }
        return recorder.exportedSpans();
    }

    List<SpanData> exportedSpans() {
        return batches.stream()
                .flatMap(List::stream)
                .toList();
    }

    List<List<SpanData>> exportedBatches() {
        return List.copyOf(batches);
    }

    int shutdownCount() {
        return shutdownCount.get();
    }

    @Override
    public CompletableResultCode export(Collection<SpanData> batch) {
        batches.add(List.copyOf(batch));
        return CompletableResultCode.ofSuccess();
    }

    @Override
    public CompletableResultCode flush() {
        return CompletableResultCode.ofSuccess();
    }

    @Override
    public CompletableResultCode shutdown() {
        shutdownCount.incrementAndGet();
        return CompletableResultCode.ofSuccess();
    }
}
