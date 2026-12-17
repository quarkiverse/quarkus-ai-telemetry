package io.quarkiverse.aitelemetry.langfuse.deployment.devservices;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.AutoClose;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.lifecycle.Startables;

import io.quarkiverse.aitelemetry.langfuse.config.LangfuseConfig;
import io.quarkiverse.aitelemetry.langfuse.deployment.devservices.config.LangfuseDevServicesConfig;
import io.quarkiverse.aitelemetry.langfuse.deployment.devservices.config.LangfuseDevServicesMappings;
import io.quarkus.deployment.builditem.DevServicesComposeProjectBuildItem;
import io.quarkus.deployment.builditem.DevServicesCustomizerBuildItem;
import io.quarkus.deployment.builditem.DevServicesRegistryBuildItem;
import io.quarkus.deployment.builditem.DevServicesResultBuildItem;
import io.quarkus.deployment.builditem.LaunchModeBuildItem;
import io.quarkus.deployment.dev.devservices.DevServicesConfig;
import io.quarkus.devservices.common.ContainerUtil;
import io.quarkus.devservices.common.Labels;
import io.quarkus.devservices.crossclassloader.runtime.RunningDevServicesRegistry;
import io.quarkus.devservices.deployment.DevServicesProcessor;
import io.quarkus.runtime.LaunchMode;
import io.quarkus.runtime.configuration.DurationConverter;
import io.smallrye.config.SmallRyeConfigBuilder;

class LangfuseDevServicesDiscoveryTests {
    private static final String PREFIX = "quarkus.ai-telemetry.langfuse.devservices.";
    private static final String GLOBAL_SHARED = "quarkus.ai-telemetry.devservices.shared";
    private static final String SERVICE = "langfuse-" + UUID.randomUUID();
    private static final String PROVIDER_SERVICE = "provider-" + SERVICE;
    private static final String PROJECT = "compose-" + SERVICE;
    private static final String IMAGE = "busybox:1.37";
    private static final DevServicesComposeProjectBuildItem NO_COMPOSE = new DevServicesComposeProjectBuildItem();

    @AutoClose
    private static final GenericContainer<?> labeled = webFixture()
            .withLabel(Labels.QUARKUS_DEV_SERVICE, SERVICE)
            .withLabel("quarkus-dev-service-langfuse", PROVIDER_SERVICE);

    @AutoClose
    private static final GenericContainer<?> compose = webFixture()
            .withLabel(Labels.QUARKUS_DEV_SERVICE, PROJECT)
            .withLabel(Labels.QUARKUS_PROCESS_UUID, RunningDevServicesRegistry.APPLICATION_UUID)
            .withLabel(Labels.DOCKER_COMPOSE_PROJECT, PROJECT)
            .withLabel(Labels.DOCKER_COMPOSE_SERVICE, "web");

    private static GenericContainer<?> webFixture() {
        return new GenericContainer<>(IMAGE)
                .withExposedPorts(3000, 3001)
                .withCommand("sh", "-c", "httpd -p 3000 && exec httpd -f -p 3001");
    }

    @BeforeAll
    static void startExternalWebServers() {
        Startables.deepStart(labeled, compose)
                .join();
    }

    private static DevServicesComposeProjectBuildItem composeProject() {
        var web = ContainerUtil.toRunningContainer(compose.getContainerInfo());
        return new DevServicesComposeProjectBuildItem(PROJECT, null, Map.of("web", List.of(web)), Map.of());
    }

    private static LangfuseDevServicesConfig settings(Map<String, String> properties) {
        return LangfuseDevServicesMappings.fromProperties(properties)
                .langfuse();
    }

    private static DevServicesResultBuildItem discover(LangfuseDevServicesConfig config, LaunchMode mode,
            DevServicesComposeProjectBuildItem project) {
        return LangfuseDevServicesProcessor.discoverOrCreateLangfuseService(project, config, mode);
    }

    @ParameterizedTest
    @ValueSource(ints = { 3000, 3001 })
    void prefersEitherServiceLabelOverCompose(int port) {
        for (var name : List.of(SERVICE, PROVIDER_SERVICE)) {
            var config = settings(Map.of(PREFIX + "service-name", name,
                    PREFIX + "langfuse.image-name", IMAGE, PREFIX + "langfuse.port", Integer.toString(port)));

            assertDiscoveredService(discover(config, LaunchMode.DEVELOPMENT, composeProject()), config, labeled, port);
        }
    }

    @ParameterizedTest
    @CsvSource({
            "DEVELOPMENT, true, false, 3000",
            "DEVELOPMENT, false, true, 3001",
            "TEST, true, true, 3000",
            "TEST, false, true, 3001"
    })
    void fallsBackToComposeOrRequestsAnOwnedStack(LaunchMode mode, boolean shared, boolean matchesName, int port) {
        var name = matchesName ? SERVICE : "other-" + SERVICE;
        var config = settings(Map.of(PREFIX + "service-name", name,
                PREFIX + "shared", Boolean.toString(shared),
                PREFIX + "langfuse.image-name", IMAGE, PREFIX + "langfuse.port", Integer.toString(port)));

        assertDiscoveredService(discover(config, mode, composeProject()), config, compose, port);
        assertOwnedService(discover(config, mode, NO_COMPOSE), name);
    }

    @Test
    void providerSharingOverridesTheGlobalFlagInBothDirections() {
        var enabled = settings(Map.of(GLOBAL_SHARED, "false", PREFIX + "shared", "true", PREFIX + "service-name", SERVICE));
        var disabled = settings(Map.of(GLOBAL_SHARED, "true", PREFIX + "shared", "false", PREFIX + "service-name", SERVICE));

        assertDiscoveredService(discover(enabled, LaunchMode.DEVELOPMENT, NO_COMPOSE), enabled, labeled, 3000);
        assertOwnedService(discover(disabled, LaunchMode.DEVELOPMENT, NO_COMPOSE), SERVICE);
    }

    @Test
    void excludesContainersFromThisProcessOnlyFromLabelDiscovery() {
        var config = settings(Map.of(PREFIX + "service-name", PROJECT, PREFIX + "langfuse.image-name", IMAGE));

        assertOwnedService(discover(config, LaunchMode.DEVELOPMENT, NO_COMPOSE), PROJECT);
        assertDiscoveredService(discover(config, LaunchMode.DEVELOPMENT, composeProject()), config, compose, 3000);
    }

    @ParameterizedTest
    @ValueSource(ints = { 3000, 3001 })
    void reportsTheSelectedMappingForTheDefaultServiceName(int port) {
        var config = settings(Map.of(PREFIX + "langfuse.port", Integer.toString(port),
                PREFIX + "langfuse.init-user-email", "dev@example.org", PREFIX + "langfuse.init-user-password", "custom",
                PREFIX + "langfuse.public-key", "pk-lf-custom", PREFIX + "langfuse.secret-key", "sk-lf-custom"));
        var request = discover(config, LaunchMode.TEST, NO_COMPOSE);
        assertOwnedService(request, "langfuse");

        try (var container = new QuarkusLangfuseContainer(config) {
            @Override
            public String getHost() {
                return labeled.getHost();
            }

            @Override
            public Integer getMappedPort(int internalPort) {
                return labeled.getMappedPort(internalPort);
            }
        }) {
            var mappedPort = labeled.getMappedPort(port);
            assertThat(container.getPort())
                    .isEqualTo(mappedPort);
            assertThat(container.getLangfuseUrl())
                    .isEqualTo("http://%s:%d".formatted(labeled.getHost(), mappedPort));
            assertExposedSettings(request.getConfig(container), config, labeled.getHost(), mappedPort);
        }
    }

    @Test
    void isolatesAnUnsharedStackAndReusesItWithinTheApplication() {
        var properties = Map.of(PREFIX + "service-name", SERVICE, PREFIX + "shared", "false",
                PREFIX + "langfuse.port", "3001", PREFIX + "langfuse.container-env.PORT", "3001");
        var config = settings(properties);
        var request = discover(config, LaunchMode.DEVELOPMENT, NO_COMPOSE);
        assertOwnedService(request, SERVICE);

        try (var application = TestApplication.create(LaunchMode.DEVELOPMENT)) {
            var started = application.startServices(request);
            var registry = application.registry();
            var running = registry.getRunningServices(request.getName(), SERVICE, request.getServiceConfig());
            assertThat(running.containerId())
                    .isNotEqualTo(labeled.getContainerId());
            var container = DockerClientFactory.lazyClient()
                    .inspectContainerCmd(running.containerId())
                    .exec();
            assertThat(container.getConfig()
                    .getLabels())
                    .containsEntry(Labels.QUARKUS_DEV_SERVICE, SERVICE)
                    .containsEntry(Labels.QUARKUS_PROCESS_UUID, RunningDevServicesRegistry.APPLICATION_UUID)
                    .containsEntry("io.quarkiverse.aitelemetry.langfuse.testcontainers.service", "langfuse-web");
            var port = ContainerUtil.toRunningContainer(container)
                    .getPortMapping(3001)
                    .orElseThrow();
            assertThat(port)
                    .isNotEqualTo(labeled.getMappedPort(3001));
            assertExposedSettings(started, config, labeled.getHost(), port);

            var next = discover(settings(properties), LaunchMode.DEVELOPMENT, NO_COMPOSE);
            var reused = application.startServices(next);
            assertThat(registry.getRunningServices(next.getName(), SERVICE, next.getServiceConfig()))
                    .isSameAs(running);
            assertThat(reused)
                    .isEqualTo(started);
        }
        assertThat(labeled.isRunning())
                .isTrue();
    }

    @Test
    void leavesExternalServicesRunningWhenTheConsumerShutsDown() {
        var config = settings(Map.of(PREFIX + "service-name", SERVICE, PREFIX + "langfuse.image-name", IMAGE));
        var labelMatch = discover(config, LaunchMode.DEVELOPMENT, composeProject());
        var composeMatch = discover(config, LaunchMode.TEST, composeProject());

        assertDiscoveredService(labelMatch, config, labeled, 3000);
        assertDiscoveredService(composeMatch, config, compose, 3000);
        try (var dev = TestApplication.create(LaunchMode.DEVELOPMENT);
                var test = TestApplication.create(LaunchMode.TEST)) {
            assertThat(dev.startServices(labelMatch))
                    .isEmpty();
            assertThat(test.startServices(composeMatch))
                    .isEmpty();
        }
        assertThat(labeled.isRunning())
                .isTrue();
        assertThat(compose.isRunning())
                .isTrue();
    }

    private record TestApplication(DevServicesRegistryBuildItem registry, DevServicesCustomizerBuildItem customizer)
            implements
                AutoCloseable {
        static TestApplication create(LaunchMode mode) {
            var buildConfig = new SmallRyeConfigBuilder()
                    .withConverter(Duration.class, 100, new DurationConverter())
                    .withMapping(DevServicesConfig.class)
                    .build();
            var global = buildConfig.getConfigMapping(DevServicesConfig.class);
            var registry = new DevServicesRegistryBuildItem(UUID.randomUUID(), global, mode, buildConfig);
            var launchMode = new LaunchModeBuildItem(mode, Optional.empty(), false, Optional.empty(), mode == LaunchMode.TEST);
            var customizer = new DevServicesProcessor().containerCustomizer(launchMode, global);
            return new TestApplication(registry, customizer);
        }

        Map<String, String> startServices(DevServicesResultBuildItem request) {
            return registry.startAll(List.of(request), List.of(customizer), List.of(), null)
                    .configs();
        }

        @Override
        public void close() {
            registry.closeOwnRunningServices();
        }
    }

    private static void assertOwnedService(DevServicesResultBuildItem result, String name) {
        assertThat(result.getName())
                .isEqualTo("langfuse-dev-service");
        assertThat(result.isStartable())
                .isTrue();
        assertThat(result.getServiceName())
                .isEqualTo(name);
    }

    private static void assertDiscoveredService(DevServicesResultBuildItem result, LangfuseDevServicesConfig config,
            GenericContainer<?> expected, int port) {
        assertThat(result.getName())
                .isEqualTo("langfuse-dev-service");
        assertThat(result.isStartable())
                .isFalse();
        assertThat(result.getContainerId())
                .isEqualTo(expected.getContainerId());
        assertThat(expected.getMappedPort(3000))
                .isNotEqualTo(expected.getMappedPort(3001));
        assertThat(result.getConfig())
                .containsOnlyKeys(QuarkusLangfuseContainer.CONFIG_LANGFUSE_UI);
        var settings = LangfuseDevServicesProcessor.provideDiscoveredConnectionSettings(List.of(result), config)
                .getConfigProvider()
                .provide(result.getConfig());
        assertExposedSettings(settings, config, expected.getHost(), expected.getMappedPort(port));
    }

    private static void assertExposedSettings(Map<String, String> exposed, LangfuseDevServicesConfig config, String host,
            int port) {
        var url = "http://%s:%d".formatted(host, port);
        var web = config.langfuse();
        assertThat(exposed)
                .containsEntry(LangfuseConfig.BASE_URL_KEY, url)
                .containsEntry("langfuse-dev-service.langfuse.ui", url)
                .containsEntry(QuarkusLangfuseContainer.CONFIG_LANGFUSE_API_ENDPOINT, url)
                .containsEntry(QuarkusLangfuseContainer.CONFIG_LANGFUSE_HTTP_SERVER, host)
                .containsEntry(QuarkusLangfuseContainer.CONFIG_LANGFUSE_PORT, Integer.toString(port))
                .containsEntry(QuarkusLangfuseContainer.CONFIG_LANGFUSE_UI_EMAIL, web.initUserEmail())
                .containsEntry(QuarkusLangfuseContainer.CONFIG_LANGFUSE_UI_PASSWORD, web.initUserPassword())
                .containsEntry(LangfuseConfig.PUBLIC_KEY, web.publicKey())
                .containsEntry(LangfuseConfig.SECRET_KEY, web.secretKey());
    }
}
