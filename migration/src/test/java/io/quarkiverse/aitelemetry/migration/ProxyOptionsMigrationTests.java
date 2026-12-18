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

class ProxyOptionsMigrationTests implements RewriteTest {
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
    void migratesJavaProxyOptions(String prefix) {
        rewriteRun(java(
                """
                        package org.acme;

                        import %1$s.config.LangfuseOtelConfig;
                        import %1$s.config.LangfuseOtelConfig.ProxyOptionsConfig;

                        class ProxySettings {
                            ProxyOptionsConfig read(LangfuseOtelConfig config) {
                                return config.proxyOptions();
                            }
                        }
                        """.formatted(prefix),
                """
                        package org.acme;

                        import io.quarkiverse.aitelemetry.core.config.OtlpProxyOptionsConfig;
                        import io.quarkiverse.aitelemetry.langfuse.config.LangfuseOtelConfig;

                        class ProxySettings {
                            OtlpProxyOptionsConfig read(LangfuseOtelConfig config) {
                                return config.proxyOptions();
                            }
                        }
                        """));
    }

    @ParameterizedTest
    @ValueSource(strings = { "io.quarkiverse.langfuse", "io.quarkiverse.aitelemetry.langfuse" })
    void migratesKotlinProxyOptions(String prefix) {
        rewriteRun(kotlin(
                """
                        package org.acme

                        import %s.config.LangfuseOtelConfig.ProxyOptionsConfig

                        fun enabled(options: ProxyOptionsConfig): Boolean = options.enabled()
                        """.formatted(prefix),
                """
                        package org.acme

                        import io.quarkiverse.aitelemetry.core.config.OtlpProxyOptionsConfig

                        fun enabled(options: OtlpProxyOptionsConfig): Boolean = options.enabled()
                        """));
    }

    @Test
    void migratesQualifiedProxyOptions() {
        rewriteRun(java(
                """
                        package org.acme;

                        import io.quarkiverse.aitelemetry.langfuse.config.LangfuseOtelConfig;

                        class Client {
                            LangfuseOtelConfig.ProxyOptionsConfig options;
                        }
                        """,
                """
                        package org.acme;

                        import io.quarkiverse.aitelemetry.core.config.OtlpProxyOptionsConfig;

                        class Client {
                            OtlpProxyOptionsConfig options;
                        }
                        """));
    }

    @Test
    void preservesUnrelatedTypesAndExistingConfiguration() {
        rewriteRun(java(
                """
                        package org.acme;

                        interface ProxyOptionsConfig {}
                        """),
                properties("""
                        quarkus.ai-telemetry.langfuse.otel.proxy-options.enabled=true
                        quarkus.ai-telemetry.langfuse.otel.proxy-options.host=proxy.test
                        quarkus.ai-telemetry.langfuse.otel.proxy-options.port=8123
                        quarkus.ai-telemetry.langfuse.otel.proxy-options.username=user
                        quarkus.ai-telemetry.langfuse.otel.proxy-options.password=test
                        quarkus.ai-telemetry.langfuse.otel.tls-configuration-name=provider
                        """, spec -> spec.path("src/main/resources/application.properties")));
    }
}
