package io.quarkiverse.aitelemetry.langfuse.deployment.devservices;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.channels.ServerSocketChannel;

import jakarta.inject.Inject;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.api.parallel.Isolated;

import io.quarkiverse.aitelemetry.langfuse.api.LangfuseApi;
import io.quarkiverse.aitelemetry.langfuse.config.LangfuseConfig;
import io.quarkus.test.QuarkusExtensionTest;

@Isolated
class LangfuseDevServicesListenerTests {
    @RegisterExtension
    static final QuarkusExtensionTest extensionTest = new QuarkusExtensionTest() {
        @Override
        public void beforeAll(ExtensionContext context) throws Exception {
            try (var channel = ServerSocketChannel.open();
                    var listener = channel.socket()) {
                listener.bind(new InetSocketAddress("localhost", 3000));
                super.beforeAll(context);
                channel.configureBlocking(false);
                try (var probe = channel.accept()) {
                    assertThat(probe)
                            .as("Unexpected connection to localhost:3000")
                            .isNull();
                }
            }
        }
    }.withEmptyApplication()
            .overrideConfigKey("quarkus.ai-telemetry.devservices.enabled", "false")
            .overrideConfigKey("quarkus.ai-telemetry.langfuse.devservices.enabled", "true")
            .addBuildChainCustomizer(chain -> LangfuseDevServicesChecks.expectOwnedServices(chain, 1));

    @Inject
    LangfuseConfig config;

    @Inject
    LangfuseApi api;

    @Test
    void honorsProviderOptInWithAnUnrelatedListenerOnTheDefaultPort() {
        assertThat(URI.create(config.baseUrl())
                .getPort())
                .isPositive()
                .isNotEqualTo(3000);
        assertThat(api.health()
                .healthHealth()
                .getStatus())
                .isEqualTo("OK");
    }
}
