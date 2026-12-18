package io.quarkiverse.aitelemetry.core.otel;

import java.security.cert.CertPathBuilderException;
import java.util.Collection;
import java.util.Objects;
import java.util.stream.Stream;

import org.jboss.logging.Logger;

import io.opentelemetry.exporter.internal.FailedExportException.HttpExportException;
import io.opentelemetry.sdk.common.CompletableResultCode;
import io.opentelemetry.sdk.trace.data.SpanData;
import io.opentelemetry.sdk.trace.export.SpanExporter;

final class FailureLoggingSpanExporter extends DelegatingSpanExporter {
    private static final Logger LOG = Logger.getLogger("io.quarkiverse.aitelemetry.core.otel.transport");
    private static final int MAX_CAUSE_DEPTH = 16;

    private final String providerName;
    private final String target;

    FailureLoggingSpanExporter(SpanExporter delegate, String providerName, OtlpDestination destination) {
        super(delegate);
        this.providerName = providerName;
        target = destination.safeLogTarget();
    }

    @Override
    public CompletableResultCode export(Collection<SpanData> spans) {
        var spanCount = spans.size();
        var result = super.export(spans);
        return result.whenComplete(() -> {
            if (!result.isSuccess()) {
                LOG.warnf("Failed to export %d span(s) to %s at %s: %s", spanCount, providerName, target,
                        describeFailure(result.getFailureThrowable()));
            }
        });
    }

    private static String describeFailure(Throwable failure) {
        return Stream.iterate(failure, Objects::nonNull, Throwable::getCause)
                .limit(MAX_CAUSE_DEPTH)
                .reduce((outer, cause) -> cause)
                .map(FailureLoggingSpanExporter::describeRootCause)
                .orElse("no cause reported");
    }

    private static String describeRootCause(Throwable cause) {
        // Response text, exception messages and attached throwables can all contain credentials.
        return switch (cause) {
            case HttpExportException http when http.failedWithResponse() ->
                "server responded with HTTP %d".formatted(http.getResponse().getStatusCode());
            case CertPathBuilderException certificate ->
                "unable to find valid certification path (%s)".formatted(certificate.getClass().getName());
            default -> cause.getClass().getName();
        };
    }
}
