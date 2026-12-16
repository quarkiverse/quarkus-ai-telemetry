package io.quarkiverse.aitelemetry.core.deployment;

import java.util.List;

import org.jboss.logging.Logger;

import io.quarkus.deployment.IsProduction;
import io.quarkus.deployment.annotations.BuildProducer;
import io.quarkus.deployment.annotations.BuildStep;
import io.quarkus.deployment.annotations.BuildSteps;
import io.quarkus.deployment.builditem.DevServicesResultBuildItem;
import io.quarkus.deployment.builditem.DockerStatusBuildItem;
import io.quarkus.deployment.builditem.FeatureBuildItem;
import io.quarkus.deployment.dev.devservices.DevServicesConfig.Enabled;

@BuildSteps(onlyIfNot = IsProduction.class, onlyIf = Enabled.class)
class AiTelemetryDevServicesProcessor {
    private static final Logger LOG = Logger.getLogger(AiTelemetryDevServicesProcessor.class);

    @BuildStep
    List<FeatureBuildItem> registerDevServicesFeatures(List<ProviderDevServicesBuildItem> providers) {
        return providers.stream()
                .map(ProviderDevServicesBuildItem::feature)
                .map(FeatureBuildItem::new)
                .toList();
    }

    @BuildStep
    void startDevServices(List<ProviderDevServicesBuildItem> providers, DockerStatusBuildItem dockerStatus,
            BuildProducer<DevServicesResultBuildItem> results) {
        for (var provider : providers) {
            var activation = DevServicesActivation.evaluate(provider.config(), provider.connectionProperty(),
                    dockerStatus::isContainerRuntimeAvailable);

            switch (activation) {
                case START_DISCOVERY -> results.produce(provider.discover());
                case RUNTIME_UNAVAILABLE -> LOG.warnf("Cannot start %s because the container runtime is unavailable",
                        provider.feature());
                case DISABLED -> LOG.debugf("%s is disabled", provider.feature());
                case EXTERNAL_CONNECTION -> LOG.debugf("Skipping %s because %s is configured",
                        provider.feature(), provider.connectionProperty());
            }
        }
    }
}
