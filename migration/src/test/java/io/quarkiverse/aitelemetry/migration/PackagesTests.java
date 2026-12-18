package io.quarkiverse.aitelemetry.migration;

import static io.quarkiverse.aitelemetry.migration.PackageStubs.LANGFUSE_LANGCHAIN4J;
import static io.quarkiverse.aitelemetry.migration.PackageStubs.LEGACY_LANGCHAIN4J;
import static org.openrewrite.java.Assertions.java;
import static org.openrewrite.kotlin.Assertions.kotlin;
import static org.openrewrite.properties.Assertions.properties;
import static org.openrewrite.test.SourceSpecs.text;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.openrewrite.java.JavaParser;
import org.openrewrite.kotlin.KotlinParser;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;
import org.openrewrite.test.TypeValidation;

class PackagesTests implements RewriteTest {
    private static final String RECIPE = "io.quarkiverse.aitelemetry.migration.MigratePackages";

    @Override
    public void defaults(RecipeSpec spec) {
        // The default of 2 cycles also proves idempotence: the second cycle must change nothing
        spec.recipeFromResources(RECIPE)
                .parser(JavaParser.fromJavaVersion().classpath(PackageStubs.classpath()))
                .parser(KotlinParser.builder().classpath(PackageStubs.classpath()))
                // The stubs only cover the old packages, so the renamed types can't be resolved after the move
                .typeValidationOptions(TypeValidation.none());
    }

    @Test
    void comLangfuseApiGoesStraightToItsFinalPackageIncludingSubpackages() {
        rewriteRun(java(
                """
                        package org.acme;

                        import com.langfuse.api.LangfuseApi;
                        import com.langfuse.api.resources.prompts.types.TextPrompt;

                        class App {
                            LangfuseApi api;
                            TextPrompt prompt;
                        }
                        """,
                """
                        package org.acme;

                        import io.quarkiverse.aitelemetry.langfuse.api.LangfuseApi;
                        import io.quarkiverse.aitelemetry.langfuse.api.resources.prompts.types.TextPrompt;

                        class App {
                            LangfuseApi api;
                            TextPrompt prompt;
                        }
                        """,
                spec -> spec.path("src/main/java/org/acme/App.java")));
    }

    @Test
    void comLangfuseTestcontainersIncludingTheWildcardImport() {
        rewriteRun(java(
                """
                        package org.acme;

                        import com.langfuse.testcontainers.*;

                        class ContainerHolder {
                            LangfuseContainer container;
                        }
                        """,
                """
                        package org.acme;

                        import io.quarkiverse.aitelemetry.langfuse.testcontainers.*;

                        class ContainerHolder {
                            LangfuseContainer container;
                        }
                        """,
                spec -> spec.path("src/test/java/org/acme/ContainerHolder.java")));
    }

    @Test
    void movesLangChain4jToCoreAndKeepsOtelAndJacksonInLangfuse() {
        rewriteRun(java(
                """
                        package org.acme;

                        import io.quarkiverse.langfuse.runtime.jackson.ChatMessageWithPlaceholdersMixin;
                        import io.quarkiverse.langfuse.runtime.langchain4j.*;
                        import io.quarkiverse.langfuse.runtime.otel.LangfuseOtelConfigBuilder;

                        class Runtime {
                            LangfuseOtelConfigBuilder builder;
                            Class<?> mixin = ChatMessageWithPlaceholdersMixin.class;
                            LangfuseLangchain4jConfigBuilder builder;
                        }
                        """,
                """
                        package org.acme;

                        import io.quarkiverse.aitelemetry.core.langchain4j.LangChain4jTracingConfigBuilder;
                        import io.quarkiverse.aitelemetry.langfuse.jackson.ChatMessageWithPlaceholdersMixin;
                        import io.quarkiverse.aitelemetry.langfuse.otel.LangfuseOtelConfigBuilder;

                        class Runtime {
                            LangfuseOtelConfigBuilder builder;
                            Class<?> mixin = ChatMessageWithPlaceholdersMixin.class;
                            LangChain4jTracingConfigBuilder builder;
                        }
                        """,
                spec -> spec.path("src/main/java/org/acme/Runtime.java")));
    }

    @ParameterizedTest
    @ValueSource(strings = { LEGACY_LANGCHAIN4J, LANGFUSE_LANGCHAIN4J })
    void migratesJavaCaptureTypesAndStaticImports(String oldPackage) {
        rewriteRun(java(
                """
                        package org.acme;

                        import static %1$s.LangfuseLangchain4jConfigSourceFactory.LC4J_TRACING_INCLUDE_PROMPT;

                        import %1$s.LangfuseLangchain4jConfigBuilder;

                        /** See {@link LangfuseLangchain4jConfigBuilder} and {@link %1$s.LangfuseLangchain4jConfigSourceFactory}. */
                        class App {
                            LangfuseLangchain4jConfigBuilder builder;
                            %1$s.LangfuseLangchain4jConfigSourceFactory factory;
                            String key = LC4J_TRACING_INCLUDE_PROMPT;
                        }
                        """
                        .formatted(oldPackage),
                """
                        package org.acme;

                        import io.quarkiverse.aitelemetry.core.langchain4j.LangChain4jTracingConfigBuilder;
                        import io.quarkiverse.aitelemetry.core.langchain4j.LangChain4jTracingConfigSourceFactory;

                        import static io.quarkiverse.aitelemetry.core.langchain4j.LangChain4jTracingConfigSourceFactory.LC4J_TRACING_INCLUDE_PROMPT;

                        /** See {@link LangChain4jTracingConfigBuilder} and {@link io.quarkiverse.aitelemetry.core.langchain4j.LangChain4jTracingConfigSourceFactory}. */
                        class App {
                            LangChain4jTracingConfigBuilder builder;
                            LangChain4jTracingConfigSourceFactory factory;
                            String key = LC4J_TRACING_INCLUDE_PROMPT;
                        }
                        """,
                spec -> spec.path("src/main/java/org/acme/App.java")));
    }

    @ParameterizedTest
    @ValueSource(strings = { LEGACY_LANGCHAIN4J, LANGFUSE_LANGCHAIN4J })
    void migratesKotlinCaptureTypesAndConstantImports(String oldPackage) {
        rewriteRun(kotlin(
                """
                        package org.acme

                        import %1$s.*
                        import %1$s.LangfuseLangchain4jConfigSourceFactory.ORDINAL

                        class App(val builder: LangfuseLangchain4jConfigBuilder, val factory: LangfuseLangchain4jConfigSourceFactory) {
                            val ordinal = ORDINAL
                        }
                        """
                        .formatted(oldPackage),
                """
                        package org.acme

                        import io.quarkiverse.aitelemetry.core.langchain4j.LangChain4jTracingConfigBuilder
                        import io.quarkiverse.aitelemetry.core.langchain4j.LangChain4jTracingConfigSourceFactory
                        import io.quarkiverse.aitelemetry.core.langchain4j.LangChain4jTracingConfigSourceFactory.ORDINAL

                        class App(val builder: LangChain4jTracingConfigBuilder, val factory: LangChain4jTracingConfigSourceFactory) {
                            val ordinal = ORDINAL
                        }
                        """,
                spec -> spec.path("src/main/kotlin/org/acme/App.kt")));
    }

    @Test
    void preservesStaticWildcardWhenImportingTheFactory() {
        rewriteRun(java(
                """
                        package org.acme;

                        import io.quarkiverse.aitelemetry.langfuse.langchain4j.LangfuseLangchain4jConfigSourceFactory;

                        import static io.quarkiverse.aitelemetry.langfuse.langchain4j.LangfuseLangchain4jConfigSourceFactory.*;

                        class App {
                            LangfuseLangchain4jConfigSourceFactory factory;
                            int ordinal = ORDINAL;
                        }
                        """,
                """
                        package org.acme;

                        import io.quarkiverse.aitelemetry.core.langchain4j.LangChain4jTracingConfigSourceFactory;

                        import static io.quarkiverse.aitelemetry.core.langchain4j.LangChain4jTracingConfigSourceFactory.*;

                        class App {
                            LangChain4jTracingConfigSourceFactory factory;
                            int ordinal = ORDINAL;
                        }
                        """,
                spec -> spec.path("src/main/java/org/acme/App.java")));
    }

    @Test
    void leavesCoreTypesAndUnrelatedNamesAlone() {
        rewriteRun(java(
                """
                        package org.acme;

                        import io.quarkiverse.aitelemetry.core.langchain4j.LangChain4jTracingConfigBuilder;
                        import io.quarkiverse.aitelemetry.core.langchain4j.LangChain4jTracingConfigSourceFactory;

                        class LangfuseLangchain4jConfigBuilder {
                            LangChain4jTracingConfigBuilder builder;
                            LangChain4jTracingConfigSourceFactory factory;
                            String other = "org.acme.LangfuseLangchain4jConfigSourceFactory";
                            String prefixed = "org.io.quarkiverse.langfuse.runtime.langchain4j.LangfuseLangchain4jConfigBuilder";
                            String similar = "io.quarkiverse.aitelemetry.langfuse.langchain4jExtra.LangfuseLangchain4jConfigBuilder";
                            String suffix = "io.quarkiverse.langfuse.runtime.langchain4j.LangfuseLangchain4jConfigSourceFactoryTest";
                        }
                        """,
                spec -> spec.path("src/main/java/org/acme/LangfuseLangchain4jConfigBuilder.java")));
    }

    @Test
    void bareIoQuarkiverseLangfuseKeepsOtherRuntimeClassesUnderRuntime() {
        // runtime.LangfuseApiCreator isn't one of the three moved subpackages, so only the root changes
        rewriteRun(java(
                """
                        package org.acme;

                        import io.quarkiverse.langfuse.LangfuseOperations;
                        import io.quarkiverse.langfuse.QuarkusLangfuseClient;
                        import io.quarkiverse.langfuse.runtime.LangfuseApiCreator;

                        class Client {
                            QuarkusLangfuseClient client;
                            LangfuseOperations operations;
                            LangfuseApiCreator creator;
                        }
                        """,
                """
                        package org.acme;

                        import io.quarkiverse.aitelemetry.langfuse.LangfuseOperations;
                        import io.quarkiverse.aitelemetry.langfuse.QuarkusLangfuseClient;
                        import io.quarkiverse.aitelemetry.langfuse.runtime.LangfuseApiCreator;

                        class Client {
                            QuarkusLangfuseClient client;
                            LangfuseOperations operations;
                            LangfuseApiCreator creator;
                        }
                        """,
                spec -> spec.path("src/main/java/org/acme/Client.java")));
    }

    @Test
    void staticImportsFullyQualifiedNamesAndJavadocLinks() {
        rewriteRun(java(
                """
                        package org.acme;

                        import static io.quarkiverse.langfuse.config.LangfuseConfig.BASE_URL_KEY;
                        import static io.quarkiverse.langfuse.util.ValidationUtils.*;

                        /**
                         * Uses {@link io.quarkiverse.langfuse.runtime.otel.LangfuseOtelConfigBuilder} and
                         * {@link com.langfuse.api.LangfuseApi}.
                         */
                        class Names {
                            io.quarkiverse.langfuse.runtime.otel.LangfuseOtelConfigBuilder builder;
                            com.langfuse.api.LangfuseApi api;
                            String key = BASE_URL_KEY;

                            String check(String s) {
                                return ensureNotBlank(s, "s");
                            }
                        }
                        """,
                """
                        package org.acme;

                        import static io.quarkiverse.aitelemetry.langfuse.config.LangfuseConfig.BASE_URL_KEY;
                        import static io.quarkiverse.aitelemetry.langfuse.util.ValidationUtils.*;

                        /**
                         * Uses {@link io.quarkiverse.aitelemetry.langfuse.otel.LangfuseOtelConfigBuilder} and
                         * {@link io.quarkiverse.aitelemetry.langfuse.api.LangfuseApi}.
                         */
                        class Names {
                            io.quarkiverse.aitelemetry.langfuse.otel.LangfuseOtelConfigBuilder builder;
                            io.quarkiverse.aitelemetry.langfuse.api.LangfuseApi api;
                            String key = BASE_URL_KEY;

                            String check(String s) {
                                return ensureNotBlank(s, "s");
                            }
                        }
                        """,
                spec -> spec.path("src/main/java/org/acme/Names.java")));
    }

    @Test
    void bothLangfuseConfigClassesLandInTheirOwnPackage() {
        // The same simple name exists in config and in testcontainers.config, so the moves must stay per package
        rewriteRun(java(
                """
                        package org.acme;

                        class Configs {
                            io.quarkiverse.langfuse.config.LangfuseConfig runtime;
                            com.langfuse.testcontainers.config.LangfuseConfig container;
                        }
                        """,
                """
                        package org.acme;

                        class Configs {
                            io.quarkiverse.aitelemetry.langfuse.config.LangfuseConfig runtime;
                            io.quarkiverse.aitelemetry.langfuse.testcontainers.config.LangfuseConfig container;
                        }
                        """,
                spec -> spec.path("src/main/java/org/acme/Configs.java")));
    }

    @Test
    void kotlinSources() {
        rewriteRun(kotlin(
                """
                        package org.acme

                        import com.langfuse.api.LangfuseApi
                        import io.quarkiverse.langfuse.config.LangfuseConfig.BASE_URL_KEY
                        import io.quarkiverse.langfuse.runtime.otel.LangfuseOtelConfigBuilder
                        import io.quarkiverse.langfuse.util.ValidationUtils

                        class KApp(val api: LangfuseApi, val builder: LangfuseOtelConfigBuilder) {
                            val key = BASE_URL_KEY
                            val mixin: io.quarkiverse.langfuse.runtime.jackson.ChatMessageWithPlaceholdersMixin? = null

                            fun check(s: String) = ValidationUtils.ensureNotBlank(s, "s")
                        }
                        """,
                """
                        package org.acme

                        import io.quarkiverse.aitelemetry.langfuse.api.LangfuseApi
                        import io.quarkiverse.aitelemetry.langfuse.config.LangfuseConfig.BASE_URL_KEY
                        import io.quarkiverse.aitelemetry.langfuse.otel.LangfuseOtelConfigBuilder
                        import io.quarkiverse.aitelemetry.langfuse.util.ValidationUtils

                        class KApp(val api: LangfuseApi, val builder: LangfuseOtelConfigBuilder) {
                            val key = BASE_URL_KEY
                            val mixin: io.quarkiverse.aitelemetry.langfuse.jackson.ChatMessageWithPlaceholdersMixin? = null

                            fun check(s: String) = ValidationUtils.ensureNotBlank(s, "s")
                        }
                        """,
                spec -> spec.path("src/main/kotlin/org/acme/KApp.kt")));
    }

    @Test
    void fullyQualifiedNamesInPropertiesValuesAndServiceFiles() {
        rewriteRun(
                properties(
                        "quarkus.arc.exclude-types=io.quarkiverse.langfuse.runtime.otel.LangfuseOtelConfigBuilder\n",
                        "quarkus.arc.exclude-types=io.quarkiverse.aitelemetry.langfuse.otel.LangfuseOtelConfigBuilder\n",
                        spec -> spec.path("src/main/resources/application.properties")),
                text(
                        "io.quarkiverse.langfuse.runtime.otel.LangfuseOtelConfigBuilder\n",
                        "io.quarkiverse.aitelemetry.langfuse.otel.LangfuseOtelConfigBuilder\n",
                        spec -> spec
                                .path("src/main/resources/META-INF/services/io.quarkus.runtime.configuration.ConfigBuilder")));
    }

    @Test
    void packageNamesInQuotedTextAndComments() {
        rewriteRun(java(
                """
                        package org.acme;

                        class Literals {
                            // see io.quarkiverse.langfuse.runtime.jackson for the mixins
                            // See io.quarkiverse.aitelemetry.langfuse.langchain4j.LangfuseLangchain4jConfigBuilder.
                            String factory = "io.quarkiverse.langfuse.runtime.langchain4j.LangfuseLangchain4jConfigSourceFactory";
                            Object a() throws Exception {
                                return Class.forName("io.quarkiverse.langfuse.runtime.otel.LangfuseOtelConfigBuilder");
                            }
                            String b() { return "com.langfuse.api.LangfuseApi"; }
                            String c() { return "com.langfuse.testcontainers.LangfuseContainer"; }
                            String d() { return "see io.quarkiverse.langfuse.runtime.langchain4j for details"; }
                            String e() { return "io.quarkiverse.langfuse.config.LangfuseConfig"; }
                            // A string that holds only the bare package is treated as the package (it may be the old groupId)
                            String f() { return "io.quarkiverse.langfuse"; }
                        }
                        """,
                """
                        package org.acme;

                        class Literals {
                            // see io.quarkiverse.aitelemetry.langfuse.jackson for the mixins
                            // See io.quarkiverse.aitelemetry.core.langchain4j.LangChain4jTracingConfigBuilder.
                            String factory = "io.quarkiverse.aitelemetry.core.langchain4j.LangChain4jTracingConfigSourceFactory";
                            Object a() throws Exception {
                                return Class.forName("io.quarkiverse.aitelemetry.langfuse.otel.LangfuseOtelConfigBuilder");
                            }
                            String b() { return "io.quarkiverse.aitelemetry.langfuse.api.LangfuseApi"; }
                            String c() { return "io.quarkiverse.aitelemetry.langfuse.testcontainers.LangfuseContainer"; }
                            String d() { return "see io.quarkiverse.aitelemetry.core.langchain4j for details"; }
                            String e() { return "io.quarkiverse.aitelemetry.langfuse.config.LangfuseConfig"; }
                            // A string that holds only the bare package is treated as the package (it may be the old groupId)
                            String f() { return "io.quarkiverse.aitelemetry.langfuse"; }
                        }
                        """,
                spec -> spec.path("src/main/java/org/acme/Literals.java")));
    }

    @Test
    void lookAlikesInQuotedTextStayUntouched() {
        rewriteRun(java(
                """
                        package org.acme;

                        class LookAlikes {
                            String coordinates() { return "io.quarkiverse.langfuse:quarkus-langfuse:0.10.0"; }
                            String other() { return "io.quarkiverse.langfuse-other"; }
                            String longer() { return "io.quarkiverse.langfuseX"; }
                            String prefixed() { return "org.io.quarkiverse.langfuse.Foo"; }
                            String dotsAreNotWildcards() { return "ioXquarkiverseYlangfuse.Foo"; }
                            String otherComLangfuse() { return "com.langfuse.other.Thing"; }
                        }
                        """,
                spec -> spec.path("src/main/java/org/acme/LookAlikes.java")));
    }

    @Test
    void packageNamesInKotlinStringsRawStringsAndTemplates() {
        rewriteRun(kotlin(
                """
                        package org.acme

                        val a = Class.forName("io.quarkiverse.langfuse.runtime.otel.LangfuseOtelConfigBuilder")
                        val builder = "io.quarkiverse.langfuse.runtime.langchain4j.LangfuseLangchain4jConfigBuilder"
                        // io.quarkiverse.aitelemetry.langfuse.langchain4j.LangfuseLangchain4jConfigSourceFactory.ORDINAL
                        val b = "${'$'}{1} com.langfuse.api.LangfuseApi"
                        val c = ""\"
                            io.quarkiverse.aitelemetry.langfuse.langchain4j
                        ""\"
                        val coordinates = "io.quarkiverse.langfuse:quarkus-langfuse:0.10.0"
                        """,
                """
                        package org.acme

                        val a = Class.forName("io.quarkiverse.aitelemetry.langfuse.otel.LangfuseOtelConfigBuilder")
                        val builder = "io.quarkiverse.aitelemetry.core.langchain4j.LangChain4jTracingConfigBuilder"
                        // io.quarkiverse.aitelemetry.core.langchain4j.LangChain4jTracingConfigSourceFactory.ORDINAL
                        val b = "${'$'}{1} io.quarkiverse.aitelemetry.langfuse.api.LangfuseApi"
                        val c = ""\"
                            io.quarkiverse.aitelemetry.core.langchain4j
                        ""\"
                        val coordinates = "io.quarkiverse.langfuse:quarkus-langfuse:0.10.0"
                        """,
                spec -> spec.path("src/main/kotlin/org/acme/Literals.kt")));
    }

    @Test
    void catchAllFirstWouldMisrouteTheSubpackages() {
        // Control: the same steps with the bare io.quarkiverse.langfuse first prove why the order is fixed
        var catchAllFirst = """
                type: specs.openrewrite.org/v1beta/recipe
                name: test.CatchAllFirst
                displayName: Catch-all first (control)
                description: Control for the step order.
                recipeList:
                  - org.openrewrite.java.ChangePackage:
                      oldPackageName: io.quarkiverse.langfuse
                      newPackageName: io.quarkiverse.aitelemetry.langfuse
                      recursive: true
                  - org.openrewrite.java.ChangePackage:
                      oldPackageName: io.quarkiverse.langfuse.runtime.otel
                      newPackageName: io.quarkiverse.aitelemetry.langfuse.otel
                      recursive: true
                """;

        rewriteRun(
                spec -> spec.recipeFromYaml(catchAllFirst, "test.CatchAllFirst"),
                java(
                        """
                                package org.acme;

                                import io.quarkiverse.langfuse.runtime.otel.LangfuseOtelConfigBuilder;

                                class Wrong {
                                    LangfuseOtelConfigBuilder builder;
                                }
                                """,
                        """
                                package org.acme;

                                import io.quarkiverse.aitelemetry.langfuse.runtime.otel.LangfuseOtelConfigBuilder;

                                class Wrong {
                                    LangfuseOtelConfigBuilder builder;
                                }
                                """,
                        spec -> spec.path("src/main/java/org/acme/Wrong.java")));
    }

    @Test
    void withoutRecursiveTheSubpackagesAreMissed() {
        // Control: ChangePackage.recursive defaults to false, so com.langfuse.api.resources.* would stay behind
        var notRecursive = """
                type: specs.openrewrite.org/v1beta/recipe
                name: test.NotRecursive
                displayName: Without recursive (control)
                description: Control for the recursive flag.
                recipeList:
                  - org.openrewrite.java.ChangePackage:
                      oldPackageName: com.langfuse.api
                      newPackageName: io.quarkiverse.aitelemetry.langfuse.api
                """;

        rewriteRun(
                spec -> spec.recipeFromYaml(notRecursive, "test.NotRecursive"),
                java(
                        """
                                package org.acme;

                                import com.langfuse.api.LangfuseApi;
                                import com.langfuse.api.resources.prompts.types.TextPrompt;

                                class Missed {
                                    LangfuseApi api;
                                    TextPrompt prompt;
                                }
                                """,
                        """
                                package org.acme;

                                import io.quarkiverse.aitelemetry.langfuse.api.LangfuseApi;
                                import com.langfuse.api.resources.prompts.types.TextPrompt;

                                class Missed {
                                    LangfuseApi api;
                                    TextPrompt prompt;
                                }
                                """,
                        spec -> spec.path("src/main/java/org/acme/Missed.java")));
    }
}
