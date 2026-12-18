package io.quarkiverse.aitelemetry.migration;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import javax.tools.ToolProvider;

/**
 * Compiles stand-ins for the original Langfuse and AI Telemetry types the package tests import, so the Java and
 * Kotlin parsers attribute types the way they do in a real project. Compiled once per JVM into {@code target/stubs}.
 */
final class PackageStubs {
    private static final Path SOURCES = Path.of("target", "stubs", "src");
    private static final Path CLASSES = Path.of("target", "stubs", "classes");
    static final String LEGACY_LANGCHAIN4J = "io.quarkiverse.langfuse.runtime.langchain4j";
    static final String LANGFUSE_LANGCHAIN4J = "io.quarkiverse.aitelemetry.langfuse.langchain4j";
    private static final String BUILDER = "public class LangfuseLangchain4jConfigBuilder {}";
    private static final String SOURCE_FACTORY = """
            public class LangfuseLangchain4jConfigSourceFactory {
                public static final int ORDINAL = 50;
                public static final String LC4J_TRACING_INCLUDE_PROMPT = "quarkus.langchain4j.tracing.include-prompt";
            }
            """;

    private static final String OTEL_CONFIG = """
            public interface LangfuseOtelBuildTimeConfig {
                enum ExportTarget { ALL, LANGFUSE_ONLY }
                ExportTarget exportTarget();
            }
            """;

    private static final String RUNTIME_OTEL_CONFIG = """
            public interface LangfuseOtelConfig {
                enum SpanFilterType { ALL, AI_ONLY }
                SpanFilterType spanFilter();
                interface ProxyOptionsConfig { boolean enabled(); }
                ProxyOptionsConfig proxyOptions();
            }
            """;

    private static final Map<String, String> TYPES = Map.ofEntries(
            Map.entry("io.quarkiverse.langfuse.config.LangfuseOtelConfig", RUNTIME_OTEL_CONFIG),
            Map.entry("io.quarkiverse.aitelemetry.langfuse.config.LangfuseOtelConfig", RUNTIME_OTEL_CONFIG),
            Map.entry("io.quarkiverse.langfuse.deployment.config.LangfuseOtelBuildTimeConfig", OTEL_CONFIG),
            Map.entry("io.quarkiverse.aitelemetry.langfuse.deployment.config.LangfuseOtelBuildTimeConfig", OTEL_CONFIG),
            Map.entry("com.langfuse.api.LangfuseApi", "public interface LangfuseApi {}"),
            Map.entry("com.langfuse.api.resources.prompts.types.TextPrompt", "public class TextPrompt {}"),
            Map.entry("com.langfuse.testcontainers.LangfuseContainer", "public class LangfuseContainer {}"),
            Map.entry("com.langfuse.testcontainers.config.LangfuseConfig", "public interface LangfuseConfig {}"),
            Map.entry("io.quarkiverse.langfuse.QuarkusLangfuseClient", "public interface QuarkusLangfuseClient {}"),
            Map.entry("io.quarkiverse.langfuse.LangfuseOperations", "public interface LangfuseOperations {}"),
            Map.entry("io.quarkiverse.langfuse.config.LangfuseConfig",
                    "public interface LangfuseConfig { String BASE_URL_KEY = \"quarkus.langfuse.base-url\"; }"),
            Map.entry("io.quarkiverse.langfuse.runtime.LangfuseApiCreator", "public class LangfuseApiCreator {}"),
            Map.entry("io.quarkiverse.langfuse.runtime.otel.LangfuseOtelConfigBuilder",
                    "public class LangfuseOtelConfigBuilder {}"),
            Map.entry("io.quarkiverse.langfuse.runtime.jackson.ChatMessageWithPlaceholdersMixin",
                    "public abstract class ChatMessageWithPlaceholdersMixin {}"),
            Map.entry(LEGACY_LANGCHAIN4J + ".LangfuseLangchain4jConfigBuilder", BUILDER),
            Map.entry(LEGACY_LANGCHAIN4J + ".LangfuseLangchain4jConfigSourceFactory", SOURCE_FACTORY),
            Map.entry(LANGFUSE_LANGCHAIN4J + ".LangfuseLangchain4jConfigBuilder", BUILDER),
            Map.entry(LANGFUSE_LANGCHAIN4J + ".LangfuseLangchain4jConfigSourceFactory", SOURCE_FACTORY),
            Map.entry("io.quarkiverse.langfuse.util.ValidationUtils",
                    "public final class ValidationUtils { public static String ensureNotBlank(String s, String n) { return s; } }"));

    private static List<Path> classpath;

    private PackageStubs() {
    }

    static synchronized List<Path> classpath() {
        if (classpath == null) {
            try {
                Files.createDirectories(CLASSES);
                var files = TYPES.entrySet().stream()
                        .map(entry -> write(entry.getKey(), entry.getValue()))
                        .map(Path::toString);
                var args = Stream.concat(Stream.of("-d", CLASSES.toString()), files).toArray(String[]::new);

                if (ToolProvider.getSystemJavaCompiler().run(null, null, null, args) != 0) {
                    throw new IllegalStateException("Compiling the package stubs failed");
                }

                classpath = List.of(CLASSES);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }

        return classpath;
    }

    private static Path write(String fqn, String declaration) {
        try {
            var file = SOURCES.resolve(fqn.replace('.', '/') + ".java");
            var packageName = fqn.substring(0, fqn.lastIndexOf('.'));
            Files.createDirectories(file.getParent());
            return Files.writeString(file, "package %s; %s".formatted(packageName, declaration));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
