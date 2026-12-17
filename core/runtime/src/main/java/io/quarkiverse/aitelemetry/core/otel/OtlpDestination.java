package io.quarkiverse.aitelemetry.core.otel;

import java.net.URI;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import io.opentelemetry.api.common.AttributeKey;
import io.quarkiverse.aitelemetry.core.config.ProviderOtelConfig;

/**
 * Immutable runtime settings and ordered span contributors for one additional OTLP HTTP exporter.
 * The URI, headers and proxy settings can contain credentials. Use {@link #safeLogTarget()} for diagnostics.
 */
public sealed interface OtlpDestination permits DefaultOtlpDestination {
    /**
     * {@return a new builder with no headers or contributors}
     */
    static Builder builder() {
        return new Builder();
    }

    /**
     * {@return an independent builder initialized from this destination's snapshot}
     * The new builder shares the contributor instances.
     */
    default Builder toBuilder() {
        return new Builder(this);
    }

    /**
     * {@return the absolute HTTP or HTTPS base URI with trailing path separators removed}
     */
    URI baseUri();

    /**
     * {@return the signal path with exactly one leading slash}
     */
    String signalPath();

    /**
     * {@return the immutable request headers}
     */
    Map<String, String> headers();

    /**
     * {@return a snapshot of the resolved span filter, TLS name and proxy settings}
     */
    ProviderOtelConfig config();

    /**
     * {@return the immutable list of contributors in registration order}
     */
    List<OtlpSpanContributor> contributors();

    /**
     * {@return the target scheme, host, explicit port and joined path without user info, queries or fragments}
     * Keep credentials out of path segments.
     */
    default String safeLogTarget() {
        var base = baseUri();
        var port = (base.getPort() == -1) ? "" : ":%d".formatted(base.getPort());
        var path = signalPath().split("[?#\\p{Cntrl}]", 2)[0];
        return "%s://%s%s%s%s".formatted(base.getScheme(), base.getHost(), port, base.getRawPath(), path);
    }

    /**
     * Builds a destination at runtime before the exporter creates its transport.
     */
    final class Builder {
        URI baseUri;
        String signalPath;
        Map<String, String> headers = Map.of();
        ProviderOtelConfig config;
        final List<OtlpSpanContributor> contributors = new ArrayList<>();

        private Builder() {
        }

        private Builder(OtlpDestination destination) {
            baseUri = destination.baseUri();
            signalPath = destination.signalPath();
            headers = destination.headers();
            config = destination.config();
            contributors.addAll(destination.contributors());
        }

        /**
         * Sets the base URI, preserving any deployment path before the signal path.
         *
         * @param baseUri absolute HTTP or HTTPS URI with a host
         * @return this builder
         */
        public Builder baseUri(URI baseUri) {
            this.baseUri = baseUri;
            return this;
        }

        /**
         * Sets the ingestion path relative to the deployment path.
         *
         * @param signalPath nonblank path with or without a leading slash
         * @return this builder
         */
        public Builder signalPath(String signalPath) {
            this.signalPath = signalPath;
            return this;
        }

        /**
         * Replaces all request headers with a copy of the supplied map.
         *
         * @param headers the request headers
         * @return this builder
         */
        public Builder headers(Map<String, String> headers) {
            this.headers = Map.copyOf(headers);
            return this;
        }

        /**
         * Selects the provider settings to snapshot when {@link #build()} runs.
         *
         * @param config the provider's runtime configuration group
         * @return this builder
         */
        public Builder config(ProviderOtelConfig config) {
            this.config = config;
            return this;
        }

        /**
         * Appends one contributor. At build time, duplicate attribute names declared by different
         * contributors are rejected across all registrations. At export time, the last write in
         * registration order wins regardless of declarations.
         *
         * @param contributor the contributor to append
         * @return this builder
         */
        public Builder addSpanContributor(OtlpSpanContributor contributor) {
            contributors.add(Objects.requireNonNull(contributor));
            return this;
        }

        /**
         * Appends contributors in list order. At build time, duplicate attribute names declared by
         * different contributors are rejected across all registrations. At export time, the last
         * write in registration order wins regardless of declarations.
         *
         * @param <T> the contributor type
         * @param contributors the contributors to append
         * @return this builder
         */
        public <T extends OtlpSpanContributor> Builder addSpanContributors(List<T> contributors) {
            this.contributors.addAll(List.copyOf(contributors));
            return this;
        }

        /**
         * Appends contributors in argument order. At build time, duplicate attribute names declared by
         * different contributors are rejected across all registrations. At export time, the last
         * write in registration order wins regardless of declarations.
         *
         * @param contributors the contributors to append
         * @return this builder
         */
        public Builder addSpanContributors(OtlpSpanContributor... contributors) {
            return addSpanContributors(List.of(contributors));
        }

        /**
         * {@return a validated destination with the current settings and registrations}
         *
         * @throws IllegalArgumentException if the base URI, signal path or configuration is missing or invalid,
         *         or multiple contributors declare the same attribute name, even with different value types
         */
        public OtlpDestination build() {
            if ((baseUri == null) || (baseUri.getHost() == null)
                    || !("http".equalsIgnoreCase(baseUri.getScheme()) || "https".equalsIgnoreCase(baseUri.getScheme()))) {
                throw new IllegalArgumentException("baseUri requires an absolute HTTP or HTTPS URI with a host");
            }
            if ((signalPath == null) || signalPath.isBlank()) {
                throw new IllegalArgumentException("signalPath is required");
            }
            if (config == null) {
                throw new IllegalArgumentException("config is required");
            }
            validateAttributeDeclarations();
            return new DefaultOtlpDestination(this);
        }

        private void validateAttributeDeclarations() {
            var declarations = new HashMap<String, Class<?>>();
            for (var contributor : contributors) {
                var names = contributor.declaredAttributeKeys()
                        .stream()
                        .map(AttributeKey::getKey)
                        .distinct()
                        .toList();
                var type = contributor.getClass();
                for (var name : names) {
                    var previous = declarations.putIfAbsent(name, type);
                    if (previous != null) {
                        throw new IllegalArgumentException("Attribute '%s' declared by both %s and %s"
                                .formatted(name, previous.getName(), type.getName()));
                    }
                }
            }
        }
    }
}
