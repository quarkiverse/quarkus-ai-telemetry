package io.quarkiverse.aitelemetry.core.otel;

import org.jboss.logging.Logger;

import io.opentelemetry.context.Context;
import io.opentelemetry.sdk.common.CompletableResultCode;
import io.opentelemetry.sdk.trace.ReadWriteSpan;
import io.opentelemetry.sdk.trace.ReadableSpan;
import io.opentelemetry.sdk.trace.SpanProcessor;
import io.opentelemetry.sdk.trace.export.BatchSpanProcessor;

final class OtlpSpanProcessor implements SpanProcessor {
    private static final Logger LOG = Logger.getLogger("io.quarkiverse.aitelemetry.core.otel.processor");

    private final String providerName;
    private final BatchSpanProcessor delegate;

    OtlpSpanProcessor(String providerName, BatchSpanProcessor delegate) {
        this.providerName = providerName;
        this.delegate = delegate;
        LOG.debugf("Initialized the %s OTLP span processor", providerName);
    }

    @Override
    public void onStart(Context parentContext, ReadWriteSpan span) {
    }

    @Override
    public boolean isStartRequired() {
        return false;
    }

    @Override
    public void onEnd(ReadableSpan span) {
        delegate.onEnd(span);
    }

    @Override
    public boolean isEndRequired() {
        return delegate.isEndRequired();
    }

    @Override
    public CompletableResultCode forceFlush() {
        return delegate.forceFlush();
    }

    @Override
    public CompletableResultCode shutdown() {
        LOG.debugf("Shutting down the %s OTLP span processor", providerName);
        var result = delegate.shutdown();
        return result.whenComplete(() -> {
            if (!result.isSuccess()) {
                LOG.warnf("Failed to shut down the %s OTLP span processor", providerName);
            }
        });
    }

    @Override
    public void close() {
        LOG.debugf("Closing the %s OTLP span processor", providerName);
        delegate.close();
    }
}
