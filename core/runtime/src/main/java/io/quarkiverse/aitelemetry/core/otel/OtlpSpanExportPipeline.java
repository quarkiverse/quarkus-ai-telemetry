package io.quarkiverse.aitelemetry.core.otel;

import java.util.Collection;
import java.util.List;

import org.jboss.logging.Logger;

import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.api.common.AttributesBuilder;
import io.opentelemetry.sdk.common.CompletableResultCode;
import io.opentelemetry.sdk.trace.data.DelegatingSpanData;
import io.opentelemetry.sdk.trace.data.SpanData;
import io.opentelemetry.sdk.trace.export.SpanExporter;
import io.quarkiverse.aitelemetry.core.config.SpanFilterType;
import io.quarkiverse.aitelemetry.core.otel.SpanContributionFailures.Callback;
import io.quarkus.tls.TlsConfigurationRegistry;
import io.vertx.core.Vertx;

final class OtlpSpanExportPipeline extends DelegatingSpanExporter {
    private static final Logger LOG = Logger.getLogger("io.quarkiverse.aitelemetry.core.otel.filter");

    private final String providerName;
    private final SpanFilterType filter;
    private final List<GuardedContributor> contributors;

    static SpanExporter create(String providerName, OtlpDestination destination, Vertx vertx,
            TlsConfigurationRegistry registry) {
        var transport = OtlpHttpSpanExporterFactory.create(providerName, destination, vertx, registry);
        return new OtlpSpanExportPipeline(providerName, destination, transport);
    }

    OtlpSpanExportPipeline(String providerName, OtlpDestination destination, SpanExporter transport) {
        super(transport);
        this.providerName = providerName;
        filter = destination.config()
                .spanFilter();
        contributors = destination.contributors()
                .stream()
                .map(GuardedContributor::new)
                .toList();
    }

    @Override
    public CompletableResultCode export(Collection<SpanData> spans) {
        var failures = new SpanContributionFailures(providerName, spans.size());
        var enriched = enrichBatch(spans, failures);
        var selected = switch (filter) {
            case ALL -> enriched;
            case AI_ONLY -> AiSpanFilter.filterWithAncestors(enriched,
                    span -> contributors.stream()
                            .anyMatch(contributor -> contributor.matchesAdditionalSpan(span, failures)));
        };
        failures.reportSummaries();
        if (LOG.isDebugEnabled()) {
            LOG.debugf("Selected %d of %d spans for %s with span filter %s", selected.size(), spans.size(), providerName,
                    filter);
        }

        return selected.isEmpty() ? CompletableResultCode.ofSuccess() : super.export(selected);
    }

    private Collection<SpanData> enrichBatch(Collection<SpanData> spans, SpanContributionFailures failures) {
        if (contributors.isEmpty()) {
            return spans;
        }
        return spans.stream()
                .map(span -> enrichSpan(span, failures))
                .toList();
    }

    private SpanData enrichSpan(SpanData original, SpanContributionFailures failures) {
        var builder = original.getAttributes()
                .toBuilder();
        for (var contributor : contributors) {
            contributor.contribute(original, builder, failures);
        }
        var attributes = builder.build();
        return new DelegatingSpanData(original) {
            @Override
            public Attributes getAttributes() {
                return attributes;
            }

            @Override
            public int getTotalAttributeCount() {
                return attributes.size();
            }
        };
    }

    private record GuardedContributor(OtlpSpanContributor delegate) {
        private void contribute(SpanData span, AttributesBuilder attributes, SpanContributionFailures failures) {
            try {
                delegate.contribute(span, attributes);
            } catch (RuntimeException failure) {
                failures.recordFailure(delegate, Callback.CONTRIBUTE, span, failure);
            }
        }

        private boolean matchesAdditionalSpan(SpanData span, SpanContributionFailures failures) {
            try {
                return delegate.matchesAdditionalSpan(span);
            } catch (RuntimeException failure) {
                failures.recordFailure(delegate, Callback.MATCH_ADDITIONAL_SPAN, span, failure);
                return false;
            }
        }
    }
}
