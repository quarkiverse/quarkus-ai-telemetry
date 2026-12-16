package io.quarkiverse.aitelemetry.core.deployment;

import java.util.List;
import java.util.Optional;

import org.jboss.jandex.DotName;

import io.quarkiverse.aitelemetry.core.deployment.config.AiTelemetryBuildTimeConfig;
import io.quarkiverse.aitelemetry.core.langchain4j.LangChain4jTracingConfigBuilder;
import io.quarkus.deployment.annotations.BuildProducer;
import io.quarkus.deployment.annotations.BuildStep;
import io.quarkus.deployment.builditem.CombinedIndexBuildItem;
import io.quarkus.deployment.builditem.OpenTelemetrySdkBuildItem;
import io.quarkus.deployment.builditem.RunTimeConfigBuilderBuildItem;

class AiTelemetryProcessor {
    private static final DotName REGISTER_AI_SERVICE = DotName.createSimple("io.quarkiverse.langchain4j.RegisterAiService");

    @BuildStep
    void detectOpenTelemetry(Optional<OpenTelemetrySdkBuildItem> sdk,
            BuildProducer<OpenTelemetryAvailableBuildItem> producer) {
        sdk.map(OpenTelemetrySdkBuildItem::isTracingBuildTimeEnabled)
                .map(OpenTelemetryAvailableBuildItem::new)
                .ifPresent(producer::produce);
    }

    @BuildStep
    void detectLangChain4j(CombinedIndexBuildItem index, BuildProducer<LangChain4jAvailableBuildItem> producer) {
        var marker = index.getIndex()
                .getClassByName(REGISTER_AI_SERVICE);
        if (marker != null) {
            producer.produce(new LangChain4jAvailableBuildItem());
        }
    }

    @BuildStep
    void registerLangChain4jTracingDefaults(
            List<LangChain4jTracingDefaultsRequestBuildItem> requests,
            Optional<LangChain4jAvailableBuildItem> langChain4j,
            Optional<OpenTelemetryAvailableBuildItem> openTelemetry,
            AiTelemetryBuildTimeConfig config,
            BuildProducer<RunTimeConfigBuilderBuildItem> builders) {
        var isTracingEnabled = openTelemetry
                .filter(OpenTelemetryAvailableBuildItem::isTracingEnabled)
                .isPresent();
        var areDefaultsEnabled = config.langchain4j()
                .tracing()
                .defaultsEnabled();

        if (!requests.isEmpty() && langChain4j.isPresent() && isTracingEnabled && areDefaultsEnabled) {
            builders.produce(new RunTimeConfigBuilderBuildItem(LangChain4jTracingConfigBuilder.class));
        }
    }
}
