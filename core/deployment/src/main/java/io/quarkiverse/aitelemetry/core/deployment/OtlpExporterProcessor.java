package io.quarkiverse.aitelemetry.core.deployment;

import java.util.List;
import java.util.Optional;

import jakarta.inject.Singleton;

import org.jboss.jandex.ClassType;
import org.jboss.jandex.DotName;

import io.quarkiverse.aitelemetry.core.deployment.ProviderOtlpExporterBuildItem.AdditionalExporter;
import io.quarkiverse.aitelemetry.core.deployment.ProviderOtlpExporterBuildItem.DefaultExporter;
import io.quarkiverse.aitelemetry.core.deployment.config.AiTelemetryBuildTimeConfig;
import io.quarkiverse.aitelemetry.core.otel.ConversationIdProcessorCreator;
import io.quarkus.arc.deployment.SyntheticBeanBuildItem;
import io.quarkus.deployment.annotations.BuildProducer;
import io.quarkus.deployment.annotations.BuildStep;
import io.quarkus.deployment.builditem.RunTimeConfigBuilderBuildItem;
import io.quarkus.runtime.configuration.ConfigurationException;

class OtlpExporterProcessor {
    private static final DotName SPAN_PROCESSOR = DotName.createSimple("io.opentelemetry.sdk.trace.SpanProcessor");
    private static final ClassType OTEL_CONFIG = ClassType.create(
            DotName.createSimple("io.quarkus.opentelemetry.runtime.config.runtime.OTelRuntimeConfig"));

    @BuildStep
    void registerExporters(List<ProviderOtlpExporterBuildItem> contributions,
            Optional<OpenTelemetryAvailableBuildItem> openTelemetry, AiTelemetryBuildTimeConfig config,
            BuildProducer<RunTimeConfigBuilderBuildItem> builders, BuildProducer<SyntheticBeanBuildItem> beans,
            BuildProducer<LangChain4jTracingDefaultsRequestBuildItem> requests) {

        var tracingEnabled = openTelemetry.map(OpenTelemetryAvailableBuildItem::isTracingEnabled)
                .orElse(false);

        if (tracingEnabled) {
            var active = contributions.stream()
                    .filter(ProviderOtlpExporterBuildItem::isEnabled)
                    .toList();

            validateDefaultExporter(active);

            active.forEach(item -> {
                switch (item.route()) {
                    case DefaultExporter route -> builders.produce(new RunTimeConfigBuilderBuildItem(route.configBuilder()));
                    case AdditionalExporter route -> beans.produce(additionalProcessor(item.providerName(), route));
                }

                if (item.requestsLangChain4jTracingDefaults()) {
                    requests.produce(new LangChain4jTracingDefaultsRequestBuildItem());
                }
            });

            if (!active.isEmpty() && config.otel().propagateConversationId()) {
                beans.produce(SyntheticBeanBuildItem.configure(SPAN_PROCESSOR)
                        .scope(Singleton.class)
                        .creator(ConversationIdProcessorCreator.class)
                        .addInjectionPoint(OTEL_CONFIG)
                        .unremovable()
                        .done());
            }
        }
    }

    private static void validateDefaultExporter(List<ProviderOtlpExporterBuildItem> active) {
        var defaults = active.stream()
                .filter(item -> item.route() instanceof DefaultExporter)
                .map(ProviderOtlpExporterBuildItem::providerName)
                .sorted()
                .toList();

        if (defaults.size() > 1) {
            throw new ConfigurationException(("Multiple providers selected DEFAULT_EXPORTER: %s. "
                    + "Choose ADDITIONAL_EXPORTER or disable tracing for all but one of these providers.")
                    .formatted(String.join(", ", defaults)));
        }
    }

    private static SyntheticBeanBuildItem additionalProcessor(String providerName, AdditionalExporter route) {
        var bean = SyntheticBeanBuildItem.configure(SPAN_PROCESSOR)
                // The destination provider can live in a reloadable application archive.
                .forceApplicationClass()
                .identifier(providerName)
                .param("providerName", providerName)
                .scope(Singleton.class)
                .creator(route.destinationProvider())
                .addInjectionPoint(OTEL_CONFIG)
                .addInjectionPoint(ClassType.create(DotName.createSimple("io.vertx.core.Vertx")))
                .addInjectionPoint(ClassType.create(DotName.createSimple("io.quarkus.tls.TlsConfigurationRegistry")))
                .unremovable();
        for (var input : route.injectionPoints()) {
            bean.addInjectionPoint(ClassType.create(input));
        }
        return bean.done();
    }
}
