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

`quarkus update` automatically runs this recipe when upgrading a project that depends on `io.quarkiverse.langfuse:quarkus-langfuse`.

To run the recipe directly with the OpenRewrite build plugin (for example, if the project was already updated to the bridge extension or does not use a Quarkus platform BOM), execute:

```shell
mvn org.openrewrite.maven:rewrite-maven-plugin:6.46.1:run \
  -Drewrite.recipeArtifactCoordinates=io.quarkiverse.aitelemetry:quarkus-ai-telemetry-migration:<version> \
  -Drewrite.activeRecipes=io.quarkiverse.aitelemetry.migration.MigrateFromQuarkusLangfuse
```

The Gradle init script, what the recipe changes, its limits and manual steps are in [Migrating from quarkus-langfuse](https://docs.quarkiverse.io/quarkus-ai-telemetry/dev/langfuse/migrating-from-quarkus-langfuse.html).

## Versioning

Released at the same version as the other artifacts. The recipe imports `quarkus-ai-telemetry-bom` at its own project version, so that version must exist.

## Build

The module must build after `bom` and `providers`. Its tests resolve the BOM and the extension at the project version from the local repository, so they need `install`, not `verify`, on those modules first:

```shell
./mvnw -pl migration -am install
```
