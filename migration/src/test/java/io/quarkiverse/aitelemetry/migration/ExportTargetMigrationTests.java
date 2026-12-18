package io.quarkiverse.aitelemetry.migration;

import static org.openrewrite.java.Assertions.java;
import static org.openrewrite.kotlin.Assertions.kotlin;
import static org.openrewrite.properties.Assertions.properties;
import static org.openrewrite.test.SourceSpecs.text;
import static org.openrewrite.yaml.Assertions.yaml;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openrewrite.java.JavaParser;
import org.openrewrite.kotlin.KotlinParser;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;
import org.openrewrite.test.TypeValidation;

class ExportTargetMigrationTests implements RewriteTest {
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
    void migratesJavaConstantsAndPreservesOtherEnums(String prefix) {
        rewriteRun(java(
                """
                        package org.acme;

                        import %s.deployment.config.LangfuseOtelBuildTimeConfig.ExportTarget;

                        class App {
                            enum Filter { ALL }
                            ExportTarget first = ExportTarget.LANGFUSE_ONLY;
                            ExportTarget second = ExportTarget.ALL;
                            Filter filter = Filter.ALL;
                            int match(ExportTarget target) {
                                return switch (target) {
                                    case ALL -> 1;
                                    case LANGFUSE_ONLY -> 2;
                                };
                            }
                        }
                        """.formatted(prefix),
                """
                        package org.acme;

                        import io.quarkiverse.aitelemetry.core.config.ExportTarget;

                        class App {
                            enum Filter { ALL }
                            ExportTarget first = ExportTarget.DEFAULT_EXPORTER;
                            ExportTarget second = ExportTarget.ADDITIONAL_EXPORTER;
                            Filter filter = Filter.ALL;
                            int match(ExportTarget target) {
                                return switch (target) {
                                    case ADDITIONAL_EXPORTER -> 1;
                                    case DEFAULT_EXPORTER -> 2;
                                };
                            }
                        }
                        """));
    }

    @ParameterizedTest
    @ValueSource(strings = { "ALL", "*" })
    void migratesJavaMemberImports(String member) {
        rewriteRun(java(
                """
                        package org.acme;

                        import static io.quarkiverse.aitelemetry.langfuse.deployment.config.LangfuseOtelBuildTimeConfig.ExportTarget.%s;

                        class App {
                            Object target = ALL;
                        }
                        """
                        .formatted(member),
                """
                        package org.acme;

                        import static io.quarkiverse.aitelemetry.core.config.ExportTarget.%s;

                        class App {
                            Object target = ADDITIONAL_EXPORTER;
                        }
                        """.formatted(member.replace("ALL", "ADDITIONAL_EXPORTER"))));
    }

    @Test
    void migratesKotlinConstants() {
        rewriteRun(kotlin(
                """
                        package org.acme

                        import io.quarkiverse.aitelemetry.langfuse.deployment.config.LangfuseOtelBuildTimeConfig.ExportTarget

                        val target = ExportTarget.ALL
                        """,
                """
                        package org.acme

                        import io.quarkiverse.aitelemetry.core.config.ExportTarget

                        val target = ExportTarget.ADDITIONAL_EXPORTER
                        """));
    }

    @Test
    void migratesOnlyLangfuseTargets() {
        rewriteRun(
                properties(
                        """
                                %dev.quarkus.langfuse.otel.export-target=LANGFUSE_ONLY
                                quarkus.ai-telemetry.langfuse.otel.export-target=all
                                quarkus.ai-telemetry.langfuse.otel.span-filter=ALL
                                other.export-target=ALL
                                """,
                        """
                                %dev.quarkus.ai-telemetry.langfuse.otel.export-target=DEFAULT_EXPORTER
                                quarkus.ai-telemetry.langfuse.otel.export-target=ADDITIONAL_EXPORTER
                                quarkus.ai-telemetry.langfuse.otel.span-filter=ALL
                                other.export-target=ALL
                                """, spec -> spec.path("src/main/resources/application.properties")),
                yaml(
                        """
                                quarkus:
                                  ai-telemetry:
                                    langfuse:
                                      otel:
                                        export-target: langfuse-only
                                        span-filter: ALL
                                "%test":
                                  quarkus.ai-telemetry.langfuse.otel.export-target: "ALL"
                                """,
                        """
                                quarkus:
                                  ai-telemetry:
                                    langfuse:
                                      otel:
                                        export-target: DEFAULT_EXPORTER
                                        span-filter: ALL
                                "%test":
                                  quarkus.ai-telemetry.langfuse.otel.export-target: "ADDITIONAL_EXPORTER"
                                """, spec -> spec.path("src/main/resources/application-dev.yml")),
                properties(
                        """
                                quarkus.ai-telemetry.langfuse.otel.export-target=DEFAULT_EXPORTER
                                %prod.quarkus.ai-telemetry.langfuse.otel.export-target=ALL_OTHER
                                quarkus.ai-telemetry.langfuse.otel.span-filter=ALL
                                quarkus.ai-telemetry.other.otel.export-target=ALL
                                """, spec -> spec.path("src/main/resources/META-INF/microprofile-config.properties")));
    }

    @Test
    void migratesRepositoryEnvironmentAndManifestValues() {
        rewriteRun(
                text("""
                        QUARKUS_LANGFUSE_OTEL_EXPORT_TARGET=LANGFUSE_ONLY
                        QUARKUS_AI_TELEMETRY_LANGFUSE_OTEL_SPAN_FILTER=ALL
                        """,
                        """
                                QUARKUS_AI_TELEMETRY_LANGFUSE_OTEL_EXPORT_TARGET=DEFAULT_EXPORTER
                                QUARKUS_AI_TELEMETRY_LANGFUSE_OTEL_SPAN_FILTER=ALL
                                """, spec -> spec.path(".env")),
                yaml("""
                        env:
                          - name: QUARKUS_AI_TELEMETRY_LANGFUSE_OTEL_EXPORT_TARGET
                            value: "ALL"
                          - name: ANOTHER_TARGET
                            value: "ALL"
                        data:
                          quarkus.langfuse.otel.export-target: langfuse-only
                        """,
                        """
                                env:
                                  - name: QUARKUS_AI_TELEMETRY_LANGFUSE_OTEL_EXPORT_TARGET
                                    value: "ADDITIONAL_EXPORTER"
                                  - name: ANOTHER_TARGET
                                    value: "ALL"
                                data:
                                  quarkus.ai-telemetry.langfuse.otel.export-target: DEFAULT_EXPORTER
                                """, spec -> spec.path("src/main/kubernetes/app.yml")));
    }

    @Test
    void migratesJavaOverrides() {
        rewriteRun(java(
                """
                        import java.util.Map;

                        class App {
                            Object overrides = Map.of("quarkus.langfuse.otel.export-target", "ALL",
                                    "quarkus.langfuse.otel.span-filter", "ALL");
                        }
                        """,
                """
                        import java.util.Map;

                        class App {
                            Object overrides = Map.of("quarkus.ai-telemetry.langfuse.otel.export-target", "ADDITIONAL_EXPORTER",
                                    "quarkus.ai-telemetry.langfuse.otel.span-filter", "ALL");
                        }
                        """));
    }

    @Test
    void migratesLegacyNestedYaml() {
        rewriteRun(yaml(
                """
                        "%prod":
                          quarkus:
                            langfuse:
                              otel:
                                export-target: ALL
                                span-filter: ALL
                        """,
                spec -> spec.path("src/main/resources/application.yaml")
                        .after(result -> {
                            org.assertj.core.api.Assertions.assertThat(result)
                                    .contains("ai-telemetry:", "export-target: ADDITIONAL_EXPORTER", "span-filter: ALL");
                            return result;
                        })));
    }

    @Test
    void migratesQualifiedEnumWithoutChangingTheConfigInterface() {
        rewriteRun(java(
                """
                        package org.acme;

                        import io.quarkiverse.aitelemetry.langfuse.deployment.config.LangfuseOtelBuildTimeConfig;

                        class App {
                            boolean isDefault(LangfuseOtelBuildTimeConfig config) {
                                return config.exportTarget() == LangfuseOtelBuildTimeConfig.ExportTarget.LANGFUSE_ONLY;
                            }
                        }
                        """,
                """
                        package org.acme;

                        import io.quarkiverse.aitelemetry.core.config.ExportTarget;
                        import io.quarkiverse.aitelemetry.langfuse.deployment.config.LangfuseOtelBuildTimeConfig;

                        class App {
                            boolean isDefault(LangfuseOtelBuildTimeConfig config) {
                                return config.exportTarget() == ExportTarget.DEFAULT_EXPORTER;
                            }
                        }
                        """));
    }

    @Test
    void migratesKotlinImportsAndOverrides() {
        rewriteRun(kotlin(
                """
                        package org.acme

                        import io.quarkiverse.langfuse.deployment.config.LangfuseOtelBuildTimeConfig.ExportTarget.LANGFUSE_ONLY

                        val target = LANGFUSE_ONLY
                        val values = mapOf("quarkus.langfuse.otel.export-target" to "langfuse-only")
                        """,
                """
                        package org.acme

                        import io.quarkiverse.aitelemetry.core.config.ExportTarget.DEFAULT_EXPORTER

                        val target = DEFAULT_EXPORTER
                        val values = mapOf("quarkus.ai-telemetry.langfuse.otel.export-target" to "DEFAULT_EXPORTER")
                        """));
    }
}
