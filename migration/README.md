# Migration

`quarkus-ai-telemetry-migration` is an [OpenRewrite](https://docs.openrewrite.org) recipe module that migrates a project from `io.quarkiverse.langfuse:quarkus-langfuse` (0.10.0 and earlier) to the renamed Quarkus AI Telemetry artifacts.

Part of [Quarkus AI Telemetry](../README.md).

## Why it exists

The project was renamed from `quarkus-langfuse`, which changed the Maven coordinates, the configuration prefix and the Java packages. This module ships the entry-point recipe `io.quarkiverse.aitelemetry.migration.MigrateFromQuarkusLangfuse` so users can apply the whole change in one run instead of by hand. See [#201](https://github.com/quarkiverse/quarkus-ai-telemetry/issues/201).

It is not a Quarkus extension, and it is not part of the BOM.

## Status

The entry-point recipe `MigrateFromQuarkusLangfuse` runs the following steps in order.

1. `MigrateMavenDependencies` updates Maven coordinates and imports the BOM.
2. `MigrateGradleDependencies` updates Gradle coordinates, the platform BOM and version catalogs.
3. `MigrateConfigKeys` and `MigrateEnvVars` update configuration.
4. `MigratePackages` moves Java and Kotlin types and packages, including Langfuse's LangChain4j capture classes and logging categories. The capture classes move to core even in projects that already use AI Telemetry coordinates.
5. `MigrateConfigKeyLiterals` updates configuration keys in Java and Kotlin string literals. It runs last because text replacements discard the syntax trees needed for type and package changes.

## Usage

For projects that import a Quarkus platform BOM and use `io.quarkiverse.langfuse:quarkus-langfuse` 0.10.0 or earlier, `quarkus update` runs the legacy migration automatically. Check whether its bundled recipe includes the exporter and LangChain4j changes below. See [#256](https://github.com/quarkiverse/quarkus-ai-telemetry/issues/256) for automatic upgrade coverage.

If you already use `io.quarkiverse.aitelemetry:quarkus-ai-telemetry-langfuse`, the legacy upgrade does not run. To migrate the classes and logging categories, run the recipe directly with the target AI Telemetry version containing these moves. Keep your current dependency coordinates. Direct execution also works for the bridge extension, projects without a platform BOM and older bundled recipes.

```shell
mvn org.openrewrite.maven:rewrite-maven-plugin:6.46.1:run \
  -Drewrite.recipeArtifactCoordinates='io.quarkiverse.aitelemetry:quarkus-ai-telemetry-migration:<version>' \
  -Drewrite.activeRecipes=io.quarkiverse.aitelemetry.migration.MigrateFromQuarkusLangfuse
```

See [Migrating Langfuse Applications](https://docs.quarkiverse.io/quarkus-ai-telemetry/dev/langfuse/migrating-from-quarkus-langfuse.html) for the Gradle init script, recipe limits and manual steps.

## OpenTelemetry export targets

Run the entry-point recipe above for both legacy and current coordinates. The property
`quarkus.ai-telemetry.langfuse.otel.export-target` now uses the shared `io.quarkiverse.aitelemetry.core.config.ExportTarget` type.
An unset target inherits `quarkus.ai-telemetry.otel.export-target`, which defaults to `ADDITIONAL_EXPORTER`.

| Removed value | Replacement |
| --- | --- |
| `ALL` or `all` | `ADDITIONAL_EXPORTER` |
| `LANGFUSE_ONLY` or `langfuse-only` | `DEFAULT_EXPORTER` |

The old values are rejected at build time. Leave `span-filter=ALL` unchanged.
The recipe handles literal values in supported configuration files and Java/Kotlin override pairs.
Review external variables (including `QUARKUS_AI_TELEMETRY_LANGFUSE_OTEL_EXPORT_TARGET`), expressions,
CI settings, custom manifests and dynamically constructed values manually. Update any remaining references
to `LangfuseOtelBuildTimeConfig.ExportTarget`, including reflection and string lookups.
Recompile consumers of `exportTarget()` because its JVM return type changed.

## Proxy options

The OpenRewrite recipe moves Java and Kotlin references to `LangfuseOtelConfig.ProxyOptionsConfig` to
`io.quarkiverse.aitelemetry.core.config.OtlpProxyOptionsConfig`. Recompile callers of `proxyOptions()` after migration.
Keep the existing `quarkus.ai-telemetry.langfuse.otel.proxy-options.*` and `quarkus.ai-telemetry.langfuse.otel.tls-configuration-name` settings.
Proxying remains disabled by default.

## Span filters

Keep existing `span-filter` keys and values. Both `AI_ONLY` and `ALL` remain valid.
If your application already sets `quarkus.ai-telemetry.otel.span-filter=ALL`, the additional Langfuse exporter now inherits that setting.
To continue sending only AI spans and their ancestors to Langfuse, set `quarkus.ai-telemetry.langfuse.otel.span-filter=AI_ONLY`.

The recipe moves references to the nested `LangfuseOtelConfig.SpanFilterType` enum to `io.quarkiverse.aitelemetry.core.config.SpanFilterType`.
Recompile Java and Kotlin callers of `LangfuseOtelConfig.spanFilter()` because its return type changed.

## LangChain4j configuration classes

The recipe moves both types from `io.quarkiverse.langfuse.runtime.langchain4j` or `io.quarkiverse.aitelemetry.langfuse.langchain4j` to `io.quarkiverse.aitelemetry.core.langchain4j`. Apply the same changes by hand if you skip the recipe.

| Removed class | Core class |
| --- | --- |
| `LangfuseLangchain4jConfigBuilder` | `LangChain4jTracingConfigBuilder` |
| `LangfuseLangchain4jConfigSourceFactory` | `LangChain4jTracingConfigSourceFactory` |

Direct consumers must update imports (including static imports) and fully qualified references and recompile.
The recipe updates package and class logging categories, including `quarkus.log.category."io.quarkiverse.aitelemetry.core.langchain4j".level` as the new package key.
Keep explicit `quarkus.langchain4j.*` settings. Manually update diagnostic checks for the source name from `LangfuseLangchain4jConfigSource` to `LangChain4jTracingConfigSource`.

## Exporter logging changes

`MigrateConfigKeys` includes `MigrateOtlpLogCategories` for application properties, application YAML and
`META-INF/microprofile-config.properties`. It moves exact class logger keys from both Langfuse packages
to [shared core categories](../docs/modules/ROOT/pages/langfuse/migrating-from-quarkus-langfuse.adoc#exporter-logging).
Review package-level settings, overlapping categories and configuration spread across files manually.
Logging configuration migration is independent of the removal of the Java types.

## Manual exporter API changes

The package rename alone cannot migrate uses of `LangfuseSpanProcessor`, `LangfuseSpanProcessorCreator`,
`LangfuseOtelConfigSourceFactory` or the factory's seven public constants. These removals have no dedicated
OpenRewrite recipes or compatibility wrappers. Check direct references and static imports under both
package prefixes, update them manually and recompile. Deployment code must also remove uses of
the Langfuse `DotNames` constants for the span processors, OpenTelemetry runtime configuration, TLS and Vert.x. The diagnostic source name remains
`LangfuseOtelConfigSource`. See the [manual migration guidance](../docs/modules/ROOT/pages/langfuse/migrating-from-quarkus-langfuse.adoc#_direct_references_to_langfuse_exporter_classes).

## Versioning

Released at the same version as the other artifacts. The recipe imports `quarkus-ai-telemetry-bom` at its own project version, so that version must exist.

## Build

The module must build after `bom` and `providers`. Its tests resolve the BOM and the extension at the project version from the local repository, so they need `install`, not `verify`, on those modules first:

```shell
./mvnw -pl migration -am install
```
