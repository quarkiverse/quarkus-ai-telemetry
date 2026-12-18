package io.quarkiverse.aitelemetry.migration;

import static org.openrewrite.properties.Assertions.properties;
import static org.openrewrite.yaml.Assertions.yaml;

import org.junit.jupiter.api.Test;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;

class OtlpLogCategoriesTests implements RewriteTest {
    @Override
    public void defaults(RecipeSpec spec) {
        spec.recipeFromResources("io.quarkiverse.aitelemetry.migration.MigrateConfigKeys");
    }

    @Test
    void movesExactClassLoggersFromBothPackagesAndPreservesLevels() {
        rewriteRun(properties(
                """
                        quarkus.log.category."io.quarkiverse.langfuse.runtime.otel.LangfuseOtelConfigSourceFactory".level=INFO
                        quarkus.log.category."io.quarkiverse.aitelemetry.langfuse.otel.LangfuseSpanProcessor".level=DEBUG
                        %test.quarkus.log.category."io.quarkiverse.langfuse.runtime.otel.LangfuseHttpClientOptionsCustomizer".min-level=TRACE
                        %dev.quarkus.log.category."io.quarkiverse.aitelemetry.langfuse.otel.FailureLoggingSpanExporter".level=DEBUG
                        quarkus.log.category."io.quarkiverse.langfuse.runtime.otel.FilteringAISpanExporter".level=TRACE
                        quarkus.log.category."io.quarkiverse.aitelemetry.langfuse.otel.LangfuseAttributeEnrichingSpanExporter".level=WARN
                        """,
                """
                        quarkus.log.category."io.quarkiverse.aitelemetry.core.otel.config".level=INFO
                        quarkus.log.category."io.quarkiverse.aitelemetry.core.otel.processor".level=DEBUG
                        %test.quarkus.log.category."io.quarkiverse.aitelemetry.core.otel.transport".min-level=TRACE
                        %dev.quarkus.log.category."io.quarkiverse.aitelemetry.core.otel.transport".level=DEBUG
                        quarkus.log.category."io.quarkiverse.aitelemetry.core.otel.filter".level=TRACE
                        quarkus.log.category."io.quarkiverse.aitelemetry.core.otel.contributors".level=WARN
                        """,
                spec -> spec.path("src/main/resources/application-dev.properties")));
    }

    @Test
    void leavesPackageLoggersExistingTargetsAndCompetingTransportLoggersForReview() {
        rewriteRun(properties(
                """
                        quarkus.log.category."io.quarkiverse.aitelemetry.langfuse.otel".level=TRACE
                        quarkus.log.category."io.quarkiverse.aitelemetry.langfuse.otel.LangfuseHttpClientOptionsCustomizer".level=ERROR
                        quarkus.log.category."io.quarkiverse.aitelemetry.langfuse.otel.FailureLoggingSpanExporter".level=WARN
                        quarkus.log.category."io.quarkiverse.aitelemetry.langfuse.otel.FilteringAISpanExporter".level=INFO
                        quarkus.log.category."io.quarkiverse.aitelemetry.core.otel.filter".level=DEBUG
                        quarkus.log.category."io.quarkiverse.aitelemetry.langfuse.otel.LangfuseSpanProcessorExtra".level=DEBUG
                        quarkus.log.category."org.other.FailureLoggingSpanExporter".level=TRACE
                        other=io.quarkiverse.aitelemetry.langfuse.otel.LangfuseSpanProcessor
                        """,
                spec -> spec.path("src/main/resources/application.properties")));
    }

    @Test
    void migratesNestedYamlWithinTheCorrectProfile() {
        rewriteRun(yaml(
                """
                        "%dev":
                          quarkus:
                            log:
                              category:
                                "io.quarkiverse.langfuse.runtime.otel.FailureLoggingSpanExporter":
                                  level: DEBUG
                                  min-level: TRACE
                        quarkus:
                          log:
                            category:
                              "io.quarkiverse.aitelemetry.langfuse.otel.LangfuseHttpClientOptionsCustomizer":
                                level: INFO
                        """,
                """
                        "%dev":
                          quarkus:
                            log:
                              category:
                                "io.quarkiverse.aitelemetry.core.otel.transport":
                                  level: DEBUG
                                  min-level: TRACE
                        quarkus:
                          log:
                            category:
                              "io.quarkiverse.aitelemetry.core.otel.transport":
                                level: INFO
                        """,
                spec -> spec.path("src/main/resources/application.yaml")));
    }

    @Test
    void leavesYamlCollisionsAndNonApplicationFilesAlone() {
        rewriteRun(yaml(
                """
                        quarkus:
                          log:
                            category:
                              "io.quarkiverse.aitelemetry.langfuse.otel.FailureLoggingSpanExporter":
                                level: WARN
                              "io.quarkiverse.aitelemetry.core.otel.transport":
                                level: INFO
                        """,
                spec -> spec.path("src/main/resources/application.yml")),
                properties("""
                        quarkus.log.category."io.quarkiverse.aitelemetry.langfuse.otel.LangfuseSpanProcessor".level=DEBUG
                        """, spec -> spec.path("src/main/resources/other.properties")));
    }

    @Test
    void migratesMicroProfileKeysAndRetainsTheProviderPackage() {
        rewriteRun(properties(
                """
                        quarkus.log.category."io.quarkiverse.langfuse.runtime.otel".level=DEBUG
                        quarkus.log.category."io.quarkiverse.langfuse.runtime.otel.LangfuseSpanProcessor".level=INFO
                        quarkus.log.category."io.quarkiverse.langfuse.runtime.otel.LangfuseSpanProcessor".min-level=DEBUG
                        """,
                """
                        quarkus.log.category."io.quarkiverse.aitelemetry.langfuse.otel".level=DEBUG
                        quarkus.log.category."io.quarkiverse.aitelemetry.core.otel.processor".level=INFO
                        quarkus.log.category."io.quarkiverse.aitelemetry.core.otel.processor".min-level=DEBUG
                        """,
                spec -> spec.path("src/main/resources/META-INF/microprofile-config.properties")));
    }

    @Test
    void migratesDottedYamlKeysWithoutChangingValuesOrUnrelatedPaths() {
        rewriteRun(yaml(
                """
                        'quarkus.log.category."io.quarkiverse.aitelemetry.langfuse.otel.FilteringAISpanExporter".level': TRACE
                        other:
                          'quarkus.log.category."io.quarkiverse.aitelemetry.langfuse.otel.FilteringAISpanExporter".level': INFO
                        """,
                """
                        'quarkus.log.category."io.quarkiverse.aitelemetry.core.otel.filter".level': TRACE
                        other:
                          'quarkus.log.category."io.quarkiverse.aitelemetry.langfuse.otel.FilteringAISpanExporter".level': INFO
                        """,
                spec -> spec.path("src/main/resources/application-prod.yaml")));
    }
}
