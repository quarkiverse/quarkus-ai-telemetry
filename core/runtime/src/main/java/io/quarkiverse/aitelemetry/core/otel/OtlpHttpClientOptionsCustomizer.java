package io.quarkiverse.aitelemetry.core.otel;

import java.util.Optional;
import java.util.function.Consumer;

import org.jboss.logging.Logger;

import io.quarkiverse.aitelemetry.core.config.OtlpProxyOptionsConfig;
import io.quarkus.tls.TlsConfiguration;
import io.quarkus.tls.TlsConfigurationRegistry;
import io.quarkus.tls.runtime.config.TlsConfigUtils;
import io.vertx.core.http.HttpClientOptions;
import io.vertx.core.net.ProxyOptions;

final class OtlpHttpClientOptionsCustomizer implements Consumer<HttpClientOptions> {
    private static final Logger LOG = Logger.getLogger("io.quarkiverse.aitelemetry.core.otel.transport");

    private final String providerName;
    private final Scheme scheme;
    private final Optional<TlsConfiguration> tlsConfiguration;
    private final OtlpProxyOptionsConfig proxyConfig;

    OtlpHttpClientOptionsCustomizer(String providerName, OtlpDestination destination, TlsConfigurationRegistry registry) {
        this.providerName = providerName;
        var baseUri = destination.baseUri();
        var config = destination.config();
        scheme = "https".equalsIgnoreCase(baseUri.getScheme()) ? Scheme.HTTPS : Scheme.HTTP;
        tlsConfiguration = (scheme == Scheme.HTTPS)
                ? TlsConfiguration.from(registry, config.tlsConfigurationName())
                        .or(registry::getDefault)
                : Optional.empty();
        proxyConfig = config.proxyOptions();
    }

    @Override
    public void accept(HttpClientOptions options) {
        if (scheme == Scheme.HTTPS) {
            configureTls(options);
        }
        if (proxyConfig.enabled()) {
            proxyConfig.host()
                    .map(this::createConfiguredProxyOptions)
                    .or(this::readJdkProxyOptions)
                    .ifPresent(options::setProxyOptions);
        }
    }

    private void configureTls(HttpClientOptions options) {
        options.setSsl(true);
        tlsConfiguration.ifPresent(configuration -> {
            TlsConfigUtils.configure(options, configuration);
            if (configuration.isTrustAll()) {
                LOG.warnf("The %s OTLP exporter uses trustAll=true. This disables certificate and hostname verification "
                        + "and allows man-in-the-middle attacks. Do not use this setting in production.", providerName);
                options.setTrustAll(true);
                options.setVerifyHost(false);
            }
        });
        // The TLS registry can overwrite the client's ALPN setting.
        options.setUseAlpn(true);
    }

    private ProxyOptions createConfiguredProxyOptions(String host) {
        LOG.debugf("Using the configured proxy for the %s OTLP exporter", providerName);
        var proxy = new ProxyOptions()
                .setHost(host);
        proxyConfig.port()
                .ifPresent(proxy::setPort);
        proxyConfig.username()
                .ifPresent(proxy::setUsername);
        proxyConfig.password()
                .ifPresent(proxy::setPassword);
        return proxy;
    }

    private Optional<ProxyOptions> readJdkProxyOptions() {
        return scheme.systemProperty("proxyHost")
                .filter(host -> !"none".equals(host))
                .map(this::createJdkProxyOptions);
    }

    private ProxyOptions createJdkProxyOptions(String host) {
        LOG.debugf("Using the JDK proxy for the %s OTLP exporter", providerName);
        var port = scheme.systemProperty("proxyPort")
                .map(Integer::parseInt)
                .orElse(scheme.defaultPort);
        var proxy = new ProxyOptions()
                .setHost(host)
                .setPort(port);
        scheme.systemProperty("proxyUser")
                .filter(user -> !user.isBlank())
                .ifPresent(proxy::setUsername);
        scheme.systemProperty("proxyPassword")
                .filter(password -> !password.isBlank())
                .ifPresent(proxy::setPassword);
        return proxy;
    }

    private enum Scheme {
        HTTP("http", 80),
        HTTPS("https", 443);

        private final String prefix;
        private final int defaultPort;

        Scheme(String prefix, int defaultPort) {
            this.prefix = prefix;
            this.defaultPort = defaultPort;
        }

        private Optional<String> systemProperty(String name) {
            return Optional.ofNullable(System.getProperty("%s.%s".formatted(prefix, name)));
        }
    }
}
