package io.quarkiverse.aitelemetry.core.deployment;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.util.Map;
import java.util.Set;

import org.eclipse.microprofile.config.ConfigProvider;
import org.jboss.jandex.DotName;
import org.jboss.shrinkwrap.api.asset.StringAsset;
import org.jboss.shrinkwrap.api.spec.JavaArchive;

import io.opentelemetry.api.common.AttributesBuilder;
import io.opentelemetry.sdk.trace.SpanProcessor;
import io.opentelemetry.sdk.trace.data.SpanData;
import io.quarkiverse.aitelemetry.core.otel.DefaultOtlpConfigBuilder;
import io.quarkiverse.aitelemetry.core.otel.OtlpDestination;
import io.quarkiverse.aitelemetry.core.otel.OtlpDestinationProvider;
import io.quarkiverse.aitelemetry.core.otel.OtlpSpanContributor;
import io.quarkus.arc.SyntheticCreationalContext;
import io.quarkus.builder.BuildChainBuilder;
import io.quarkus.builder.item.SimpleBuildItem;
import io.quarkus.deployment.builditem.RunTimeConfigBuilderBuildItem;

public final class ExampleExporters {
    static final String SOURCE = "ExampleOtlpConfigSource";

    static void addProviderClasses(JavaArchive archive) {
        archive.addClasses(ExampleProvider.class, ExampleProvider.RuntimeConfig.class,
                ExampleProvider.RuntimeConfig.OpenTelemetry.class, ExampleExporters.class,
                Destination.class, Defaults.class, Marker.class)
                .addAsManifestResource(new StringAsset(ExampleProvider.RuntimeConfig.class.getName()),
                        "quarkus-config-roots.list");
    }

    static void registerDefault(BuildChainBuilder chain, String name, boolean enabled) {
        chain.addBuildStep(context -> context.produce(ProviderOtlpExporterBuildItem.defaultExporter()
                .providerName(name)
                .enabled(enabled)
                .requestLangChain4jTracingDefaults(true)
                .configBuilder(Defaults.class)
                .build()))
                .produces(ProviderOtlpExporterBuildItem.class)
                .build();
    }

    static void registerAdditional(BuildChainBuilder chain, String name, boolean enabled) {
        chain.addBuildStep(context -> context.produce(ProviderOtlpExporterBuildItem.additionalExporter()
                .providerName(name)
                .enabled(enabled)
                .requestLangChain4jTracingDefaults(true)
                .destinationProvider(Destination.class)
                .addInjectionPoint(DotName.createSimple(ExampleProvider.RuntimeConfig.class))
                .build()))
                .produces(ProviderOtlpExporterBuildItem.class)
                .build();
    }

    static void registerIneligibleExporters(BuildChainBuilder chain) {
        registerDefault(chain, "first", true);
        registerDefault(chain, "second", true);
        registerAdditional(chain, "third", true);
        verifyDefaultBuilders(chain, 0);
    }

    static void verifyDefaultBuilders(BuildChainBuilder chain, int expected) {
        chain.addBuildStep(context -> {
            assertThat(context.consumeMulti(RunTimeConfigBuilderBuildItem.class))
                    .extracting(RunTimeConfigBuilderBuildItem::getBuilderClassName)
                    .filteredOn(Defaults.class.getName()::equals)
                    .hasSize(expected);
            context.produce(new ExportCheck());
        })
                .consumes(RunTimeConfigBuilderBuildItem.class)
                .produces(ExportCheck.class)
                .build()
                .addFinal(ExportCheck.class);
    }

    private static final class ExportCheck extends SimpleBuildItem {
    }

    public static final class Defaults extends DefaultOtlpConfigBuilder {
        public Defaults() {
            super(SOURCE, Set.of(ExampleProvider.BASE_URL_KEY));
        }

        @Override
        protected String endpoint(Map<String, String> inputs) {
            return inputs.get(ExampleProvider.BASE_URL_KEY)
                    .concat("/standard");
        }

        @Override
        protected String headers(Map<String, String> inputs) {
            return "X-Example=standard";
        }

        @Override
        protected String protocol() {
            return "http/protobuf";
        }
    }

    public static final class Destination extends OtlpDestinationProvider {
        @Override
        protected OtlpDestination createDestination(SyntheticCreationalContext<SpanProcessor> context) {
            var config = context.getInjectedReference(ExampleProvider.RuntimeConfig.class);
            var provider = (String) context.getParams()
                    .get("providerName");
            var origin = ConfigProvider.getConfig()
                    .getValue(ExampleProvider.BASE_URL_KEY, URI.class);
            return OtlpDestination.builder()
                    .baseUri(origin)
                    .signalPath(provider)
                    .headers(Map.of("X-Example", provider))
                    .config(config.otel())
                    .addSpanContributor(new Marker(provider))
                    .build();
        }
    }

    record Marker(String provider) implements OtlpSpanContributor {
        @Override
        public void contribute(SpanData span, AttributesBuilder attributes) {
            attributes.put("example.destination.".concat(provider), true);
        }

        @Override
        public boolean matchesAdditionalSpan(SpanData span) {
            return span.getName()
                    .equals("observation-".concat(provider));
        }
    }
}
