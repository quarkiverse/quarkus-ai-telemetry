package io.quarkiverse.aitelemetry.langfuse.deployment.devservices;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkus.builder.BuildContext;
import io.quarkus.deployment.builditem.DevServicesResultBuildItem;
import io.quarkus.deployment.builditem.FeatureBuildItem;
import io.quarkus.deployment.pkg.builditem.ArtifactResultBuildItem;
import io.quarkus.test.ProdBuildResults;
import io.quarkus.test.ProdModeTestBuildStep;
import io.quarkus.test.ProdModeTestResults;
import io.quarkus.test.QuarkusProdModeTest;

class LangfuseDevServicesProductionTests {
    @RegisterExtension
    static final QuarkusProdModeTest production = new QuarkusProdModeTest()
            .withEmptyApplication()
            .addBuildChainCustomizerEntries(new QuarkusProdModeTest.BuildChainCustomizerEntry(
                    CountLangfuseServices.class, List.of(ArtifactResultBuildItem.class),
                    List.of(DevServicesResultBuildItem.class, FeatureBuildItem.class)));

    @ProdBuildResults
    ProdModeTestResults build;

    @Test
    void excludesLangfuseDevServicesFromProduction() {
        assertThat(build.getResults())
                .filteredOn(result -> "langfuse-check".equals(result.getType()))
                .singleElement()
                .satisfies(result -> assertThat(result.getMetadata())
                        .containsEntry("services", "0")
                        .containsEntry("features", "0"));
    }

    public static final class CountLangfuseServices extends ProdModeTestBuildStep {
        public CountLangfuseServices(Map<String, Object> context) {
            super(context);
        }

        @Override
        public void execute(BuildContext context) {
            var services = context.consumeMulti(DevServicesResultBuildItem.class)
                    .stream()
                    .filter(result -> LangfuseDevServicesProcessor.FEATURE.equals(result.getName()))
                    .count();
            var features = context.consumeMulti(FeatureBuildItem.class)
                    .stream()
                    .filter(feature -> LangfuseDevServicesProcessor.FEATURE.equals(feature.getName()))
                    .count();
            context.produce(new ArtifactResultBuildItem(null, "langfuse-check",
                    Map.of("services", Long.toString(services), "features", Long.toString(features))));
        }
    }
}
