# Migration

`quarkus-ai-telemetry-migration` is an [OpenRewrite](https://docs.openrewrite.org) recipe module that migrates a project from `io.quarkiverse.langfuse:quarkus-langfuse` (0.10.0 and earlier) to the renamed Quarkus AI Telemetry artifacts.

Part of [Quarkus AI Telemetry](../README.md).

## Why it exists

The project was renamed from `quarkus-langfuse`, which changed the Maven coordinates, the configuration prefix and the Java packages. This module ships the entry-point recipe `io.quarkiverse.aitelemetry.migration.MigrateFromQuarkusLangfuse` so users can apply the whole change in one run instead of by hand. See [#201](https://github.com/quarkiverse/quarkus-ai-telemetry/issues/201).

It is not a Quarkus extension, and it is not part of the BOM.

## Status

In progress. The entry-point recipe `MigrateFromQuarkusLangfuse` runs the following steps in order.

1. `MigrateMavenDependencies` updates Maven coordinates and imports the BOM.
2. `MigrateGradleDependencies` updates Gradle coordinates, the platform BOM and version catalogs.
3. `MigrateConfigKeys` and `MigrateEnvVars` update configuration.
4. `MigratePackages` moves Java and Kotlin types and packages, including Langfuse's LangChain4j capture classes and logging categories. The capture classes move to core even in projects that already use AI Telemetry coordinates.
5. `MigrateConfigKeyLiterals` updates configuration keys in Java and Kotlin string literals. It runs last because text replacements discard the syntax trees needed for type and package changes.

## Usage

For projects that import a Quarkus platform BOM and use `io.quarkiverse.langfuse:quarkus-langfuse` 0.10.0 or earlier, `quarkus update` runs the legacy migration automatically. Check whether its bundled recipe includes the LangChain4j moves below.

If you already use `io.quarkiverse.aitelemetry:quarkus-ai-telemetry-langfuse`, the legacy upgrade does not run. To migrate the classes and logging categories, run the recipe directly with the target AI Telemetry version containing these moves. Keep your current dependency coordinates. Direct execution also works for the bridge extension, projects without a platform BOM and older bundled recipes.

```shell
mvn org.openrewrite.maven:rewrite-maven-plugin:6.46.1:run \
  -Drewrite.recipeArtifactCoordinates='io.quarkiverse.aitelemetry:quarkus-ai-telemetry-migration:<version>' \
  -Drewrite.activeRecipes=io.quarkiverse.aitelemetry.migration.MigrateFromQuarkusLangfuse
```

See [Migrating Langfuse Applications](https://docs.quarkiverse.io/quarkus-ai-telemetry/dev/langfuse/migrating-from-quarkus-langfuse.html) for the Gradle init script, recipe limits and manual steps.

## LangChain4j configuration classes

The recipe moves both types from `io.quarkiverse.langfuse.runtime.langchain4j` or `io.quarkiverse.aitelemetry.langfuse.langchain4j` to `io.quarkiverse.aitelemetry.core.langchain4j`. Apply the same changes by hand if you skip the recipe.

| Removed class | Core class |
| --- | --- |
| `LangfuseLangchain4jConfigBuilder` | `LangChain4jTracingConfigBuilder` |
| `LangfuseLangchain4jConfigSourceFactory` | `LangChain4jTracingConfigSourceFactory` |

Direct consumers must update imports (including static imports) and fully qualified references and recompile.
The recipe updates package and class logging categories, including `quarkus.log.category."io.quarkiverse.aitelemetry.core.langchain4j".level` as the new package key.
Keep explicit `quarkus.langchain4j.*` settings. Manually update diagnostic checks for the source name from `LangfuseLangchain4jConfigSource` to `LangChain4jTracingConfigSource`.

## Versioning

Released at the same version as the other artifacts. The recipe imports `quarkus-ai-telemetry-bom` at its own project version, so that version must exist.

## Build

The module must build after `bom` and `providers`. Its tests resolve the BOM and the extension at the project version from the local repository, so they need `install`, not `verify`, on those modules first:

```shell
./mvnw -pl migration -am install
```
