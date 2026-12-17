package io.quarkiverse.aitelemetry.core.otel;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;

import io.quarkiverse.aitelemetry.core.config.OtlpProxyOptionsConfig;
import io.quarkiverse.aitelemetry.core.config.ProviderOtelConfig;
import io.quarkiverse.aitelemetry.core.config.SpanFilterType;

record DefaultOtlpDestination(URI baseUri, String signalPath, Map<String, String> headers,
        ProviderOtelConfig config, List<OtlpSpanContributor> contributors) implements OtlpDestination {

    DefaultOtlpDestination(Builder builder) {
        this(builder.baseUri, builder.signalPath, builder.headers, builder.config, builder.contributors);
    }

    DefaultOtlpDestination {
        baseUri = normalizeBaseUri(baseUri);
        signalPath = "/".concat(signalPath.replaceFirst("^/+", ""));
        headers = Map.copyOf(headers);
        config = new ConfigSnapshot(config);
        contributors = List.copyOf(contributors);
    }

    private static URI normalizeBaseUri(URI baseUri) {
        var path = baseUri.getRawPath();
        if (path.endsWith("/")) {
            // Preserve raw escapes and any query or fragment while trimming only the path.
            var prefix = "%s://%s".formatted(baseUri.getScheme(), baseUri.getRawAuthority());
            var suffix = baseUri.toString()
                    .substring(prefix.length() + path.length());
            return URI.create("%s%s%s".formatted(prefix, path.replaceFirst("/+$", ""), suffix));
        }
        return baseUri;
    }

    @Override
    public String toString() {
        return "OtlpDestination[target=%s]".formatted(safeLogTarget());
    }

    private record ConfigSnapshot(SpanFilterType spanFilter, Optional<String> tlsConfigurationName,
            OtlpProxyOptionsConfig proxyOptions) implements ProviderOtelConfig {
        private ConfigSnapshot(ProviderOtelConfig config) {
            this(config.spanFilter(), config.tlsConfigurationName(), new ProxySnapshot(config.proxyOptions()));
        }

        @Override
        public String toString() {
            return "ConfigSnapshot[spanFilter=%s]".formatted(spanFilter);
        }
    }

    private record ProxySnapshot(boolean enabled, Optional<String> host, OptionalInt port,
            Optional<String> username, Optional<String> password) implements OtlpProxyOptionsConfig {
        private ProxySnapshot(OtlpProxyOptionsConfig proxy) {
            this(proxy.enabled(), proxy.host(), proxy.port(), proxy.username(), proxy.password());
        }

        @Override
        public String toString() {
            return "ProxySnapshot[enabled=%s]".formatted(enabled);
        }
    }
}
