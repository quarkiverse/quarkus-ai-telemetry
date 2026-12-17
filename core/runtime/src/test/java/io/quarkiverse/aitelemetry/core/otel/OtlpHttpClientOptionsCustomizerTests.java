package io.quarkiverse.aitelemetry.core.otel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.net.URI;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;

import org.jboss.logmanager.Level;
import org.jboss.logmanager.Logger;
import org.jboss.logmanager.formatters.PatternFormatter;
import org.jboss.logmanager.handlers.QueueHandler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Isolated;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import io.quarkiverse.aitelemetry.core.config.OtlpProxyOptionsConfig;
import io.quarkiverse.aitelemetry.core.config.ProviderOtelConfig;
import io.quarkiverse.aitelemetry.core.config.SpanFilterType;
import io.quarkus.tls.TlsConfiguration;
import io.quarkus.tls.TlsConfigurationRegistry;
import io.vertx.core.buffer.Buffer;
import io.vertx.core.http.HttpClientOptions;
import io.vertx.core.net.ClientSSLOptions;
import io.vertx.core.net.PemTrustOptions;
import io.vertx.core.net.ProxyOptions;
import io.vertx.core.net.ProxyType;

@Isolated
class OtlpHttpClientOptionsCustomizerTests {
    private static final List<String> JDK_PROXY_PROPERTIES = List.of(
            "http.proxyHost", "http.proxyPort", "http.proxyUser", "http.proxyPassword",
            "https.proxyHost", "https.proxyPort", "https.proxyUser", "https.proxyPassword");

    private final TlsConfigurationRegistry registry = mock(TlsConfigurationRegistry.class);
    private final ProviderOtelConfig config = mock(ProviderOtelConfig.class);
    private final OtlpProxyOptionsConfig proxy = mock(OtlpProxyOptionsConfig.class);
    private final Map<String, String> originalProperties = new HashMap<>();
    private final PemTrustOptions trustOptions = new PemTrustOptions()
            .addCertValue(Buffer.buffer("example-certificate"));

    @BeforeEach
    void prepareProviderConfigAndClearJdkProxyProperties() {
        when(config.spanFilter())
                .thenReturn(SpanFilterType.AI_ONLY);
        when(config.proxyOptions())
                .thenReturn(proxy);
        for (var name : JDK_PROXY_PROPERTIES) {
            originalProperties.put(name, System.clearProperty(name));
        }
    }

    @AfterEach
    void restoreJdkProxyProperties() {
        for (var entry : originalProperties.entrySet()) {
            if (entry.getValue() == null) {
                System.clearProperty(entry.getKey());
            } else {
                System.setProperty(entry.getKey(), entry.getValue());
            }
        }
    }

    @Test
    void ignoresUnknownTlsConfigurationForPlainHttp() {
        when(config.tlsConfigurationName())
                .thenReturn(Optional.of("missing"));
        var options = customizeClient("http");

        verifyNoInteractions(registry);
        assertThat(options.toJson())
                .isEqualTo(new HttpClientOptions().toJson());
    }

    @Test
    void appliesResolvedTlsConfigurationBeforeForcingAlpn() {
        when(config.tlsConfigurationName())
                .thenReturn(Optional.of("example-tls"));
        var configuration = mockTlsConfiguration(false);
        when(registry.get("example-tls"))
                .thenReturn(Optional.of(configuration));

        var customizer = createCustomizer("HTTPS");
        verify(registry)
                .get("example-tls");
        verify(registry, never())
                .getDefault();
        var options = new HttpClientOptions()
                .setUseAlpn(false);
        customizer.accept(options);

        assertThat(options)
                .returns(true, HttpClientOptions::isSsl)
                .returns(true, HttpClientOptions::isUseAlpn)
                .returns(true, HttpClientOptions::isForceSni)
                .returns(trustOptions, HttpClientOptions::getTrustOptions)
                .returns(false, HttpClientOptions::isTrustAll)
                .returns(true, HttpClientOptions::isVerifyHost);
    }

    @Test
    void rejectsUnknownTlsNameBeforeCreatingTheSender() {
        when(config.tlsConfigurationName())
                .thenReturn(Optional.of("missing"));

        assertThatThrownBy(() -> createCustomizer("https"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("missing");
        verify(registry, never())
                .getDefault();
    }

    @Test
    void appliesDefaultTlsConfigurationWhenNeitherNameIsSet() {
        var configuration = mockTlsConfiguration(false);
        when(registry.getDefault())
                .thenReturn(Optional.of(configuration));

        var options = customizeClient("https");

        verify(registry, never())
                .get(anyString());
        assertThat(options)
                .returns(true, HttpClientOptions::isSsl)
                .returns(true, HttpClientOptions::isUseAlpn)
                .returns(trustOptions, HttpClientOptions::getTrustOptions);
    }

    @Test
    void enablesSslAndAlpnEvenWithoutADefaultTlsConfiguration() {
        var options = customizeClient("https");

        verify(registry)
                .getDefault();
        assertThat(options)
                .returns(true, HttpClientOptions::isSsl)
                .returns(true, HttpClientOptions::isUseAlpn)
                .returns(null, HttpClientOptions::getTrustOptions)
                .returns(false, HttpClientOptions::isTrustAll)
                .returns(true, HttpClientOptions::isVerifyHost);
    }

    @Test
    void disablesVerificationForDefaultTrustAllConfiguration() {
        var configuration = mockTlsConfiguration(true);
        when(registry.getDefault())
                .thenReturn(Optional.of(configuration));

        assertThat(customizeClient("https"))
                .returns(true, HttpClientOptions::isTrustAll)
                .returns(false, HttpClientOptions::isVerifyHost);
    }

    @Test
    void warnsAboutNamedTrustAllWithoutLoggingConnectionDetails() {
        when(config.tlsConfigurationName())
                .thenReturn(Optional.of("unsafe"));
        enableConfiguredProxy();
        var configuration = mockTlsConfiguration(true);
        when(registry.get("unsafe"))
                .thenReturn(Optional.of(configuration));
        var logger = Logger.getLogger("io.quarkiverse.aitelemetry.core.otel.transport");
        var previousLevel = logger.getLevel();
        try (var handler = new QueueHandler()) {
            handler.setFormatter(new PatternFormatter("%p %s"));
            logger.addHandler(handler);
            logger.setLevel(Level.DEBUG);
            try {
                var options = customizeClient("https");

                assertThat(options)
                        .returns(true, HttpClientOptions::isTrustAll)
                        .returns(false, HttpClientOptions::isVerifyHost);
                assertThat(handler.getQueueAsStrings())
                        .satisfiesExactly(
                                message -> assertThat(message)
                                        .contains("WARN", "trustAll=true", "hostname verification"),
                                message -> assertThat(message)
                                        .contains("DEBUG", "configured proxy"))
                        .allSatisfy(message -> assertThat(message)
                                .contains("Example")
                                .doesNotContain("proxy.test", "proxy-user", "proxy-secret", "url-secret", "token-secret"));
            } finally {
                logger.removeHandler(handler);
                logger.setLevel(previousLevel);
            }
        }
    }

    @ParameterizedTest
    @ValueSource(strings = { "http", "https" })
    void ignoresConfiguredAndJdkProxiesWhenDisabled(String scheme) {
        when(proxy.host())
                .thenReturn(Optional.of("proxy.test"));
        System.setProperty("%s.proxyHost".formatted(scheme), "jdk.test");

        assertThat(customizeClient(scheme))
                .extracting(HttpClientOptions::getProxyOptions)
                .isNull();
    }

    @ParameterizedTest
    @CsvSource({ "http, false", "https, true" })
    void prefersConfiguredProxyOverJdkProperties(String scheme, boolean isHttps) {
        enableConfiguredProxy();
        System.setProperty("%s.proxyHost".formatted(scheme), "jdk.test");
        System.setProperty("%s.proxyPort".formatted(scheme), "8080");

        assertThat(customizeClient(scheme))
                .returns(isHttps, HttpClientOptions::isSsl)
                .extracting(HttpClientOptions::getProxyOptions)
                .isNotNull()
                .returns(ProxyType.HTTP, ProxyOptions::getType)
                .returns("proxy.test", ProxyOptions::getHost)
                .returns(8888, ProxyOptions::getPort)
                .returns("proxy-user", ProxyOptions::getUsername)
                .returns("proxy-secret", ProxyOptions::getPassword);
    }

    @ParameterizedTest
    @ValueSource(strings = { "http", "https" })
    void keepsVertxDefaultsForAnExplicitHostWithoutPortOrCredentials(String scheme) {
        when(proxy.enabled())
                .thenReturn(true);
        when(proxy.host())
                .thenReturn(Optional.of("proxy.test"));
        System.setProperty("%s.proxyHost".formatted(scheme), "jdk.test");
        System.setProperty("%s.proxyPort".formatted(scheme), "8080");
        System.setProperty("%s.proxyUser".formatted(scheme), "jdk-user");
        System.setProperty("%s.proxyPassword".formatted(scheme), "jdk-secret");

        assertThat(customizeClient(scheme))
                .extracting(HttpClientOptions::getProxyOptions)
                .isNotNull()
                .returns("proxy.test", ProxyOptions::getHost)
                .returns(ProxyOptions.DEFAULT_PORT, ProxyOptions::getPort)
                .returns(null, ProxyOptions::getUsername)
                .returns(null, ProxyOptions::getPassword);
    }

    @ParameterizedTest
    @CsvSource({ "http, 8080", "https, 8443" })
    void selectsJdkProxyAndCredentialsForTheDestinationScheme(String scheme, int port) {
        when(proxy.enabled())
                .thenReturn(true);
        System.setProperty("http.proxyHost", "http.test");
        System.setProperty("http.proxyPort", "8080");
        System.setProperty("http.proxyUser", "http-user");
        System.setProperty("http.proxyPassword", "http-secret");
        System.setProperty("https.proxyHost", "https.test");
        System.setProperty("https.proxyPort", "8443");
        System.setProperty("https.proxyUser", "https-user");
        System.setProperty("https.proxyPassword", "https-secret");

        assertThat(customizeClient(scheme))
                .extracting(HttpClientOptions::getProxyOptions)
                .isNotNull()
                .returns(ProxyType.HTTP, ProxyOptions::getType)
                .returns("%s.test".formatted(scheme), ProxyOptions::getHost)
                .returns(port, ProxyOptions::getPort)
                .returns("%s-user".formatted(scheme), ProxyOptions::getUsername)
                .returns("%s-secret".formatted(scheme), ProxyOptions::getPassword);
    }

    @ParameterizedTest
    @CsvSource({ "http, 80", "https, 443" })
    void usesSchemeDefaultPortAndIgnoresBlankJdkCredentials(String scheme, int defaultPort) {
        when(proxy.enabled())
                .thenReturn(true);
        System.setProperty("%s.proxyHost".formatted(scheme), "jdk.test");
        System.setProperty("%s.proxyUser".formatted(scheme), " ");
        System.setProperty("%s.proxyPassword".formatted(scheme), "");

        assertThat(customizeClient(scheme))
                .extracting(HttpClientOptions::getProxyOptions)
                .isNotNull()
                .returns(defaultPort, ProxyOptions::getPort)
                .returns(null, ProxyOptions::getUsername)
                .returns(null, ProxyOptions::getPassword);
    }

    @ParameterizedTest
    @ValueSource(strings = { "http", "https" })
    void connectsDirectlyWhenJdkProxyHostIsMissingOrNone(String scheme) {
        when(proxy.enabled())
                .thenReturn(true);
        var withoutHost = customizeClient(scheme);
        System.setProperty("%s.proxyHost".formatted(scheme), "none");

        assertThat(List.of(withoutHost, customizeClient(scheme)))
                .extracting(HttpClientOptions::getProxyOptions)
                .containsOnlyNulls();
    }

    private void enableConfiguredProxy() {
        when(proxy.enabled())
                .thenReturn(true);
        when(proxy.host())
                .thenReturn(Optional.of("proxy.test"));
        when(proxy.port())
                .thenReturn(OptionalInt.of(8888));
        when(proxy.username())
                .thenReturn(Optional.of("proxy-user"));
        when(proxy.password())
                .thenReturn(Optional.of("proxy-secret"));
    }

    private TlsConfiguration mockTlsConfiguration(boolean trustAll) {
        var sslOptions = new ClientSSLOptions()
                .setTrustOptions(trustOptions)
                .setUseAlpn(false);
        var configuration = mock(TlsConfiguration.class);
        when(configuration.getClientSSLOptions())
                .thenReturn(sslOptions);
        when(configuration.usesSni())
                .thenReturn(true);
        when(configuration.isTrustAll())
                .thenReturn(trustAll);
        return configuration;
    }

    private HttpClientOptions customizeClient(String scheme) {
        var options = new HttpClientOptions();
        createCustomizer(scheme)
                .accept(options);
        return options;
    }

    private OtlpHttpClientOptionsCustomizer createCustomizer(String scheme) {
        var destination = OtlpDestination.builder()
                .baseUri(URI.create("%s://user:url-secret@example.test?token=token-secret".formatted(scheme)))
                .signalPath("/v1/traces")
                .config(config)
                .build();
        return new OtlpHttpClientOptionsCustomizer("Example", destination, registry);
    }
}
