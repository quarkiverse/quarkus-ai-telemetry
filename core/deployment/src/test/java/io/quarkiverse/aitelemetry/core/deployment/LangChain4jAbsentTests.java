package io.quarkiverse.aitelemetry.core.deployment;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkus.bootstrap.classloading.QuarkusClassLoader;
import io.quarkus.test.QuarkusExtensionTest;

class LangChain4jAbsentTests extends BaseAiTelemetryTests {
    @RegisterExtension
    static final QuarkusExtensionTest extensionTest = withOpenTelemetry(state -> assertThat(state)
            .contains(true))
            .addBuildChainCustomizer(BaseAiTelemetryTests::registerCaptureRequest)
            .addBuildChainCustomizer(chain -> registerCaptureConsumer(chain, 1, 0))
            .addBuildChainCustomizer(chain -> registerLangChain4jConsumer(chain, marker -> assertThat(marker)
                    .isEmpty()))
            .setExcludedDependencies(Set.of(LANGCHAIN4J, LANGCHAIN4J_DEPLOYMENT));

    @Test
    void skipsCaptureWithoutLangChain4j() {
        assertNoCaptureSource();
    }

    @Test
    void detectsOnlyOpenTelemetryWithoutLangChain4j() {
        assertThat(QuarkusClassLoader.isClassPresentAtRuntime("io.quarkiverse.langchain4j.RegisterAiService"))
                .isFalse();
    }
}
