package io.quarkiverse.aitelemetry.langfuse.deployment.devservices;

import static org.assertj.core.api.Assertions.assertThat;

import io.quarkus.builder.BuildChainBuilder;
import io.quarkus.builder.item.SimpleBuildItem;
import io.quarkus.deployment.builditem.DevServicesResultBuildItem;

final class LangfuseDevServicesChecks {
    private LangfuseDevServicesChecks() {
    }

    static void expectOwnedServices(BuildChainBuilder chain, int expectedLangfuseResults) {
        chain.addBuildStep(context -> {
            assertThat(context.consumeMulti(DevServicesResultBuildItem.class))
                    .filteredOn(result -> LangfuseDevServicesProcessor.FEATURE.equals(result.getName()))
                    .hasSize(expectedLangfuseResults)
                    .allMatch(DevServicesResultBuildItem::isStartable);
            context.produce(new LangfuseDevServicesCheckedBuildItem());
        })
                .consumes(DevServicesResultBuildItem.class)
                .produces(LangfuseDevServicesCheckedBuildItem.class)
                .build()
                .addFinal(LangfuseDevServicesCheckedBuildItem.class);
    }

    private static final class LangfuseDevServicesCheckedBuildItem extends SimpleBuildItem {
    }
}
