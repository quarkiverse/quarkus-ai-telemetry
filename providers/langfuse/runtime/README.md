# Langfuse Runtime

`quarkus-ai-telemetry-langfuse` is the Quarkus extension runtime artifact of the Langfuse provider. It is the dependency applications add.

Part of the [Langfuse provider](../README.md).

## Why it exists

Quarkus splits an extension into a runtime module (code that runs in the application) and a [deployment module](../deployment/README.md) (build-time processing). This is the runtime half.

## What it contains

- Configuration in `io.quarkiverse.aitelemetry.langfuse.config` (prefix `quarkus.ai-telemetry.langfuse`)
- CDI bean creators in `io.quarkiverse.aitelemetry.langfuse.runtime` for `LangfuseApi` and the Quarkus Langfuse clients, and the Quarkus HTTP client in `io.quarkiverse.aitelemetry.langfuse.client`
- The higher-level `LangfuseOperations` / `AsyncLangfuseOperations` API in `io.quarkiverse.aitelemetry.langfuse.api`
- OpenTelemetry span export in `io.quarkiverse.aitelemetry.langfuse.otel` and the Jackson mixin in `...langfuse.jackson`
- `META-INF/quarkus-extension.yaml`, the extension descriptor, whose `guide` points at the [Langfuse documentation](../../../docs/modules/ROOT/pages/langfuse/index.adoc)

The compiled classes of the [client](../client/README.md) module are unpacked into this module's JAR during `prepare-package`.

## How it relates

Published to Maven Central and managed by the [BOM](../../../bom/README.md). The deployment module depends on it.

This module brings in [core runtime](../../../core/runtime/README.md) transitively for applications. OpenTelemetry and Quarkus LangChain4j remain optional.
Core supplies the [LangChain4j capture defaults](../../../docs/modules/ROOT/pages/langfuse/opentelemetry.adoc) requested by Langfuse. `LangfuseOtelConfigBuilder` derives the built-in exporter defaults. `LangfuseOtlpDestinationProvider` supplies the additional destination and `LangfuseSpanContributor` handles enrichment and matching.

## Span export

With `export-target=ADDITIONAL_EXPORTER`, the dedicated exporter adds `langfuse.environment` to each span and renders
core's resolved messages as `langfuse.trace.input` and `langfuse.trace.output` before filtering.
The filter inherits `quarkus.ai-telemetry.otel.span-filter` unless overridden for Langfuse.
The default `AI_ONLY` filter keeps spans with a `gen_ai.*` attribute other than `gen_ai.conversation.id`,
spans with any `langfuse.observation.*` attribute and their same-trace ancestors in the current batch.
An environment-only span can survive only as an ancestor. `span-filter=ALL` keeps the entire enriched batch.

`export-target=DEFAULT_EXPORTER` uses the standard Quarkus OTLP exporter without either step.
See [OpenTelemetry Integration](../../../docs/modules/ROOT/pages/langfuse/opentelemetry.adoc) for the message formats and settings.

## Build

```shell
./mvnw -pl providers/langfuse/runtime -am install
```
