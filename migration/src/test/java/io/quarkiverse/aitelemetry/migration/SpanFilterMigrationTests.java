package io.quarkiverse.aitelemetry.migration;

import static org.openrewrite.java.Assertions.java;
import static org.openrewrite.kotlin.Assertions.kotlin;
import static org.openrewrite.properties.Assertions.properties;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openrewrite.java.JavaParser;
import org.openrewrite.kotlin.KotlinParser;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;
import org.openrewrite.test.TypeValidation;

class SpanFilterMigrationTests implements RewriteTest {
    @Override
    public void defaults(RecipeSpec spec) {
        spec.recipeFromResources("io.quarkiverse.aitelemetry.migration.MigrateFromQuarkusLangfuse")
                .parser(JavaParser.fromJavaVersion()
                        .classpath(PackageStubs.classpath()))
                .parser(KotlinParser.builder()
                        .classpath(PackageStubs.classpath()))
                .typeValidationOptions(TypeValidation.none());
    }

    @ParameterizedTest
    @ValueSource(strings = { "io.quarkiverse.langfuse", "io.quarkiverse.aitelemetry.langfuse" })
    void migratesFilterTypeAndPreservesConstants(String prefix) {
        rewriteRun(java(
                """
                        package org.acme;

                        import %1$s.config.LangfuseOtelConfig;
                        import %1$s.config.LangfuseOtelConfig.SpanFilterType;

                        class Filters {
                            SpanFilterType read(LangfuseOtelConfig config) {
                                return config.spanFilter();
                            }
                            boolean keepAll(SpanFilterType filter) {
                                return filter == SpanFilterType.ALL;
                            }
                        }
                        """.formatted(prefix),
                """
                        package org.acme;

                        import io.quarkiverse.aitelemetry.core.config.SpanFilterType;
                        import io.quarkiverse.aitelemetry.langfuse.config.LangfuseOtelConfig;

                        class Filters {
                            SpanFilterType read(LangfuseOtelConfig config) {
                                return config.spanFilter();
                            }
                            boolean keepAll(SpanFilterType filter) {
                                return filter == SpanFilterType.ALL;
                            }
                        }
                        """));
    }

    @ParameterizedTest
    @ValueSource(strings = { "ALL", "*" })
    void migratesStaticFilterImports(String member) {
        rewriteRun(java(
                """
                        package org.acme;

                        import static io.quarkiverse.aitelemetry.langfuse.config.LangfuseOtelConfig.SpanFilterType.%s;

                        class Filters {
                            Object filter = ALL;
                        }
                        """.formatted(member),
                """
                        package org.acme;

                        import static io.quarkiverse.aitelemetry.core.config.SpanFilterType.%s;

                        class Filters {
                            Object filter = ALL;
                        }
                        """.formatted(member)));
    }

    @Test
    void migratesQualifiedFilter() {
        rewriteRun(java(
                """
                        package org.acme;

                        import io.quarkiverse.aitelemetry.langfuse.config.LangfuseOtelConfig;

                        class App {
                            boolean onlyAi(LangfuseOtelConfig config) {
                                return config.spanFilter() == LangfuseOtelConfig.SpanFilterType.AI_ONLY;
                            }
                        }
                        """,
                """
                        package org.acme;

                        import io.quarkiverse.aitelemetry.core.config.SpanFilterType;
                        import io.quarkiverse.aitelemetry.langfuse.config.LangfuseOtelConfig;

                        class App {
                            boolean onlyAi(LangfuseOtelConfig config) {
                                return config.spanFilter() == SpanFilterType.AI_ONLY;
                            }
                        }
                        """));
    }

    @ParameterizedTest
    @ValueSource(strings = { "io.quarkiverse.langfuse", "io.quarkiverse.aitelemetry.langfuse" })
    void migratesKotlinFilterType(String prefix) {
        rewriteRun(kotlin(
                """
                        package org.acme

                        import %s.config.LangfuseOtelConfig.SpanFilterType

                        val filter = SpanFilterType.AI_ONLY
                        """.formatted(prefix),
                """
                        package org.acme

                        import io.quarkiverse.aitelemetry.core.config.SpanFilterType

                        val filter = SpanFilterType.AI_ONLY
                        """));
    }

    @Test
    void distinguishesFilterAllFromTargetAll() {
        rewriteRun(java(
                """
                        package org.acme;

                        import io.quarkiverse.aitelemetry.langfuse.config.LangfuseOtelConfig.SpanFilterType;
                        import io.quarkiverse.aitelemetry.langfuse.deployment.config.LangfuseOtelBuildTimeConfig.ExportTarget;

                        class Both {
                            ExportTarget target = ExportTarget.ALL;
                            SpanFilterType filter = SpanFilterType.ALL;
                        }
                        """,
                """
                        package org.acme;

                        import io.quarkiverse.aitelemetry.core.config.ExportTarget;
                        import io.quarkiverse.aitelemetry.core.config.SpanFilterType;

                        class Both {
                            ExportTarget target = ExportTarget.ADDITIONAL_EXPORTER;
                            SpanFilterType filter = SpanFilterType.ALL;
                        }
                        """),
                properties("""
                        quarkus.ai-telemetry.otel.span-filter=ALL
                        quarkus.ai-telemetry.langfuse.otel.span-filter=AI_ONLY
                        """, spec -> spec.path("src/main/resources/application.properties")));
    }
}
