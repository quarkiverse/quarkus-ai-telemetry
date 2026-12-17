package io.quarkiverse.aitelemetry.core.config;

import java.util.Optional;
import java.util.OptionalInt;

import io.quarkus.runtime.annotations.ConfigGroup;
import io.smallrye.config.WithDefault;

/**
 * Provider-specific proxy settings for OTLP HTTP export.
 */
@ConfigGroup
public interface OtlpProxyOptionsConfig {
    /**
     * Whether to use a proxy. Without an explicit host, the exporter reads the JDK system
     * properties {@code https.proxyHost}, {@code https.proxyPort}, {@code https.proxyUser} and
     * {@code https.proxyPassword}, or their {@code http.*} counterparts for HTTP.
     * If no proxy host is configured, the exporter connects directly.
     */
    @WithDefault("false")
    boolean enabled();

    /**
     * The proxy host.
     */
    Optional<String> host();

    /**
     * The proxy port for an explicit host. If omitted, Vert.x uses its default port (3128).
     */
    OptionalInt port();

    /**
     * The proxy username.
     */
    Optional<String> username();

    /**
     * The proxy password.
     */
    Optional<String> password();
}
