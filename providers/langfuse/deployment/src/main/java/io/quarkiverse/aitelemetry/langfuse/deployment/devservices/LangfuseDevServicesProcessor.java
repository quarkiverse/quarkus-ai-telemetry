package io.quarkiverse.aitelemetry.langfuse.deployment.devservices;

import java.util.List;

import org.jboss.logging.Logger;

import io.quarkiverse.aitelemetry.core.deployment.ProviderDevServicesBuildItem;
import io.quarkiverse.aitelemetry.langfuse.config.LangfuseConfig;
import io.quarkiverse.aitelemetry.langfuse.deployment.config.LangfuseBuildTimeConfig;
import io.quarkiverse.aitelemetry.langfuse.deployment.devservices.config.LangfuseDevServicesConfig;
import io.quarkiverse.aitelemetry.langfuse.testcontainers.config.LangfuseContainerConfig;
import io.quarkus.deployment.annotations.BuildStep;
import io.quarkus.deployment.builditem.DevServicesComposeProjectBuildItem;
import io.quarkus.deployment.builditem.DevServicesResultBuildItem;
import io.quarkus.deployment.builditem.LaunchModeBuildItem;
import io.quarkus.devservices.common.ComposeLocator;
import io.quarkus.devservices.common.ContainerLocator;
import io.quarkus.runtime.LaunchMode;

public class LangfuseDevServicesProcessor {
    private static final Logger LOG = Logger.getLogger(LangfuseDevServicesProcessor.class);

    public static final String FEATURE = "langfuse-dev-service";
    public static final String PROVIDER = "langfuse";

    static final String DEV_SERVICE_LABEL = "quarkus-dev-service-langfuse";

    @BuildStep
    ProviderDevServicesBuildItem registerLangfuseDevServices(LangfuseBuildTimeConfig config, LaunchModeBuildItem launchMode,
            DevServicesComposeProjectBuildItem composeProject) {
        var devServices = config.devservices();

        return ProviderDevServicesBuildItem.builder()
                .feature(FEATURE)
                .config(devServices)
                .connectionProperty(LangfuseConfig.BASE_URL_KEY)
                .discovery(() -> discoverOrCreateLangfuseService(composeProject, devServices, launchMode.getLaunchMode()))
                .build();
    }

    static DevServicesResultBuildItem discoverOrCreateLangfuseService(
            DevServicesComposeProjectBuildItem composeProjectBuildItem,
            LangfuseDevServicesConfig devServicesConfig,
            LaunchMode launchMode) {

        var web = devServicesConfig.langfuse();
        var port = web.port();

        return ContainerLocator.locateContainerWithLabels(port, DEV_SERVICE_LABEL)
                .locateContainer(devServicesConfig.serviceName(), devServicesConfig.shared(), launchMode)
                .or(() -> ComposeLocator.locateContainer(composeProjectBuildItem, List.of(web.imageName()), port, launchMode,
                        false))
                .map(containerAddress -> {
                    var config = QuarkusLangfuseContainer.getExposedConfig(devServicesConfig, containerAddress.getHost(),
                            containerAddress.getPort());

                    return DevServicesResultBuildItem.discovered()
                            .feature(FEATURE)
                            .containerId(containerAddress.getId())
                            .description("Langfuse")
                            .config(config)
                            .build();
                })
                .orElseGet(() -> createOwnedLangfuseService(devServicesConfig));
    }

    private static DevServicesResultBuildItem createOwnedLangfuseService(LangfuseDevServicesConfig devServicesConfig) {
        var containerConfig = devServicesConfig.toLangfuseContainerConfig();

        return DevServicesResultBuildItem.owned()
                .feature(FEATURE)
                .description("Langfuse")
                .serviceName(devServicesConfig.serviceName())
                .serviceConfig(containerConfig)
                .startable(() -> new QuarkusLangfuseContainer(containerConfig))
                .postStartHook(container -> devServiceStarted(container, containerConfig))
                .configProvider(QuarkusLangfuseContainer.getExposedConfig(devServicesConfig))
                .build();
    }

    private static void devServiceStarted(QuarkusLangfuseContainer container, LangfuseContainerConfig config) {
        LOG.infof(
                """

                        Dev Services for Langfuse started.
                          Other applications in dev mode will find it automatically.
                          For Quarkus applications in production mode, you can connect to this instance by starting you application with -D%s=%s.
                          Log in with:
                            Email: %s
                            Password: %s
                        """,
                LangfuseConfig.BASE_URL_KEY, container.getConnectionInfo(), config.langfuse().initUserEmail(),
                config.langfuse().initUserPassword());
    }
}
