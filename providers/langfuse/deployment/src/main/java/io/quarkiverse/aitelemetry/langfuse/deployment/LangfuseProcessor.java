package io.quarkiverse.aitelemetry.langfuse.deployment;

import jakarta.enterprise.context.ApplicationScoped;

import org.jboss.jandex.ClassType;

import io.quarkiverse.aitelemetry.core.deployment.ProviderOtlpExporterBuildItem;
import io.quarkiverse.aitelemetry.langfuse.api.AsyncLangfuseOperations;
import io.quarkiverse.aitelemetry.langfuse.api.LangfuseOperations;
import io.quarkiverse.aitelemetry.langfuse.api.spi.LangfuseApiBuilderFactory;
import io.quarkiverse.aitelemetry.langfuse.client.QuarkusLangfuseApiBuilderFactory;
import io.quarkiverse.aitelemetry.langfuse.deployment.config.LangfuseBuildTimeConfig;
import io.quarkiverse.aitelemetry.langfuse.otel.LangfuseOtelConfigBuilder;
import io.quarkiverse.aitelemetry.langfuse.otel.LangfuseOtlpDestinationProvider;
import io.quarkiverse.aitelemetry.langfuse.runtime.LangfuseApiCreator;
import io.quarkiverse.aitelemetry.langfuse.runtime.QuarkusLangfuseAsyncClientCreator;
import io.quarkiverse.aitelemetry.langfuse.runtime.QuarkusLangfuseClientCreator;
import io.quarkus.arc.deployment.AdditionalBeanBuildItem;
import io.quarkus.arc.deployment.SyntheticBeanBuildItem;
import io.quarkus.deployment.annotations.BuildProducer;
import io.quarkus.deployment.annotations.BuildStep;
import io.quarkus.deployment.builditem.FeatureBuildItem;
import io.quarkus.deployment.builditem.nativeimage.ServiceProviderBuildItem;

class LangfuseProcessor {
    private static final String FEATURE = "langfuse";

    @BuildStep
    FeatureBuildItem feature() {
        return new FeatureBuildItem(FEATURE);
    }

    /**
     * Registers the higher-level API operations explicitly rather than relying on bean discovery: the
     * runtime module's {@code META-INF/beans.xml} is the only thing that would otherwise make these
     * classes visible to ArC, and its removal would silently drop the beans.
     */
    @BuildStep
    AdditionalBeanBuildItem langfuseOperations() {
        return AdditionalBeanBuildItem.builder()
                .addBeanClasses(LangfuseOperations.class, AsyncLangfuseOperations.class)
                .setUnremovable()
                .setDefaultScope(io.quarkus.arc.processor.DotNames.APPLICATION_SCOPED)
                .build();
    }

    /**
     * Registers the client and API beans.
     * <p>
     * Each is a reserved bean with priority {@code 0}, the combination {@code defaultBean()} used to
     * stand for before it was deprecated for removal in Quarkus 4: an application that declares a bean
     * of the same type wins.
     */
    @BuildStep
    void generateLangfuseBeans(BuildProducer<SyntheticBeanBuildItem> beanProducer) {
        beanProducer.produce(
                SyntheticBeanBuildItem
                        .configure(DotNames.QUARKUS_LANGFUSE_CLIENT)
                        .reserve(true)
                        .priority(0)
                        .scope(ApplicationScoped.class)
                        .creator(QuarkusLangfuseClientCreator.class)
                        .addInjectionPoint(ClassType.create(DotNames.LANGFUSE_CONFIG))
                        .done());

        beanProducer.produce(
                SyntheticBeanBuildItem
                        .configure(DotNames.QUARKUS_LANGFUSE_ASYNC_CLIENT)
                        .reserve(true)
                        .priority(0)
                        .scope(ApplicationScoped.class)
                        .creator(QuarkusLangfuseAsyncClientCreator.class)
                        .addInjectionPoint(ClassType.create(DotNames.LANGFUSE_CONFIG))
                        .done());

        beanProducer.produce(
                SyntheticBeanBuildItem
                        .configure(DotNames.LANGFUSE_API)
                        .reserve(true)
                        .priority(0)
                        .scope(ApplicationScoped.class)
                        .creator(LangfuseApiCreator.class)
                        .addInjectionPoint(ClassType.create(DotNames.QUARKUS_LANGFUSE_CLIENT))
                        .addInjectionPoint(ClassType.create(DotNames.QUARKUS_LANGFUSE_ASYNC_CLIENT))
                        .addInjectionPoint(ClassType.create(DotNames.LANGFUSE_CONFIG))
                        .done());
    }

    @BuildStep
    ServiceProviderBuildItem nativeImageServiceProviderRegistration() {
        return new ServiceProviderBuildItem(LangfuseApiBuilderFactory.class.getName(),
                QuarkusLangfuseApiBuilderFactory.class.getName());
    }

    @BuildStep
    ProviderOtlpExporterBuildItem registerTraceExporter(LangfuseBuildTimeConfig config) {
        var otel = config.otel();
        return switch (otel.exportTarget()) {
            case DEFAULT_EXPORTER -> ProviderOtlpExporterBuildItem.defaultExporter()
                    .providerName(FEATURE)
                    .enabled(otel.enabled())
                    .configBuilder(LangfuseOtelConfigBuilder.class)
                    .requestLangChain4jTracingDefaults(true)
                    .build();
            case ADDITIONAL_EXPORTER -> ProviderOtlpExporterBuildItem.additionalExporter()
                    .providerName(FEATURE)
                    .enabled(otel.enabled())
                    .destinationProvider(LangfuseOtlpDestinationProvider.class)
                    .addInjectionPoint(DotNames.LANGFUSE_CONFIG)
                    .requestLangChain4jTracingDefaults(true)
                    .build();
        };
    }
}
