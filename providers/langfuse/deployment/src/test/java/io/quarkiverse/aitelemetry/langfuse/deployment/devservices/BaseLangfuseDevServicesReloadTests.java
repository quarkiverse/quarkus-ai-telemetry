package io.quarkiverse.aitelemetry.langfuse.deployment.devservices;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;

import org.jboss.shrinkwrap.api.asset.StringAsset;
import org.junit.jupiter.api.AutoClose;

import io.quarkus.builder.Version;
import io.quarkus.maven.dependency.Dependency;
import io.quarkus.test.QuarkusDevModeTest;
import io.quarkus.test.common.http.TestHTTPResource;

abstract class BaseLangfuseDevServicesReloadTests {
    @TestHTTPResource("/connections")
    URI connections;

    @AutoClose
    final HttpClient client = HttpClient.newHttpClient();

    static QuarkusDevModeTest createDevApplication(String serviceName) {
        var properties = """
                quarkus.http.port=0
                quarkus.console.enabled=false
                quarkus.otel.enabled=false
                quarkus.ai-telemetry.langfuse.devservices.service-name=%s
                """.formatted(serviceName);
        return new QuarkusDevModeTest()
                .setForcedDependencies(List.of(Dependency.of("io.quarkus", "quarkus-rest", Version.getVersion())))
                .withApplicationRoot(app -> app.addClass(LangfuseConnectionResource.class)
                        .addAsResource(new StringAsset(properties), "application.properties"));
    }

    static void configureApplicationConnection(QuarkusDevModeTest dev, String url) {
        dev.modifyResourceFile("application.properties", original -> original + """
                %%dev.quarkus.ai-telemetry.langfuse.base-url=%s
                %%dev.quarkus.ai-telemetry.langfuse.public-key=pk-lf-quarkus
                %%dev.quarkus.ai-telemetry.langfuse.secret-key=sk-lf-quarkus
                """.formatted(url));
    }

    static void removeApplicationConnection(QuarkusDevModeTest dev) {
        dev.modifyResourceFile("application.properties", original -> original.substring(0, original.indexOf("%dev.")));
    }

    HttpResponse<String> requestConnection(URI uri) throws IOException, InterruptedException {
        var request = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofMinutes(4))
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    void assertApplicationConnection(String url) throws IOException, InterruptedException {
        var response = requestConnection(connections);
        assertThat(response.statusCode())
                .isEqualTo(200);
        assertThat(response.body())
                .startsWith("%s keysMatchSource=true serviceSettings=0 ".formatted(url))
                .contains("application.properties");
    }

    void assertHealthyProject() throws IOException, InterruptedException {
        var response = requestConnection(connections.resolve("/connections/health"));
        assertThat(response.statusCode())
                .isEqualTo(200);
        assertThat(response.body())
                .isEqualTo("OK quarkus-dev-project");
    }
}
