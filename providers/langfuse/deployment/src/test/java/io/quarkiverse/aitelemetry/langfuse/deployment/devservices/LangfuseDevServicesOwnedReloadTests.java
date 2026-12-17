package io.quarkiverse.aitelemetry.langfuse.deployment.devservices;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.testcontainers.DockerClientFactory;

import com.github.dockerjava.api.model.Container;

import io.quarkus.devservices.common.ContainerUtil;
import io.quarkus.devservices.common.Labels;
import io.quarkus.test.QuarkusDevModeTest;

class LangfuseDevServicesOwnedReloadTests extends BaseLangfuseDevServicesReloadTests {
    private static final String SERVICE = "langfuse-" + UUID.randomUUID();

    @RegisterExtension
    static final QuarkusDevModeTest dev = createDevApplication(SERVICE);

    @Test
    void reusesReplacesAndReleasesTheOwnedStackOnReload() throws Exception {
        var initial = verifyOwnedService();
        dev.modifyResourceFile("application.properties", old -> old + "test.unrelated=changed\n");
        assertThat(verifyOwnedService())
                .isEqualTo(initial);

        dev.modifyResourceFile("application.properties",
                old -> old + "quarkus.ai-telemetry.langfuse.devservices.worker.container-env.EXTRA=1\n");
        var replacement = verifyOwnedService();
        assertThat(replacement.containerId())
                .isNotEqualTo(initial.containerId());

        configureApplicationConnection(dev, replacement.url());
        assertApplicationConnection(replacement.url());
        assertThat(runningWebContainers())
                .isEmpty();

        var external = "http://localhost:18080";
        dev.modifyResourceFile("application.properties", old -> old.replace(replacement.url(), external));
        assertApplicationConnection(external);
        assertThat(runningWebContainers())
                .isEmpty();

        removeApplicationConnection(dev);
        assertThat(verifyOwnedService().containerId())
                .isNotIn(initial.containerId(), replacement.containerId());
    }

    private OwnedService verifyOwnedService() throws IOException, InterruptedException {
        var response = requestConnection(connections);
        assertThat(response.statusCode())
                .isEqualTo(200);
        var containers = runningWebContainers();
        assertThat(containers)
                .hasSize(1);
        var id = containers.getFirst()
                .getId();
        var container = DockerClientFactory.lazyClient()
                .inspectContainerCmd(id)
                .exec();
        var port = ContainerUtil.toRunningContainer(container)
                .getPortMapping(3000)
                .orElseThrow();
        var host = DockerClientFactory.instance()
                .dockerHostIpAddress();
        var url = "http://%s:%d".formatted(host, port);
        assertThat(response.body())
                .isEqualTo("%s keysMatchSource=true serviceSettings=6 DevServicesConfigSource".formatted(url));
        assertHealthyProject();
        return new OwnedService(id, url);
    }

    private static List<Container> runningWebContainers() {
        return DockerClientFactory.lazyClient()
                .listContainersCmd()
                .withLabelFilter(Map.of(Labels.QUARKUS_DEV_SERVICE, SERVICE))
                .exec();
    }

    private record OwnedService(String containerId, String url) {
    }
}
