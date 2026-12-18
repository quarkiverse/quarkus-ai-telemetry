# Providers

`quarkus-ai-telemetry-providers-parent` (packaging `pom`) aggregates one module per observability provider.

Part of [Quarkus AI Telemetry](../README.md).

## Why it exists

Every provider has runtime and deployment modules, any provider-specific helpers, and its own README, CONTEXT.md and documentation.
Providers depend on [core](../core/README.md) for build-time detection of OpenTelemetry and Quarkus LangChain4j.
Core also resolves GenAI messages and selects AI spans with their ancestors from each export batch.
Each provider supplies connection settings, message rendering and additional matching rules. Core registers the chosen exporter. Providers can request application-wide LangChain4j capture defaults from core.
Providers can adopt shared settings from core. Langfuse inherits the trace export preference, target and span filter.
See [Adding a Provider](../docs/modules/ROOT/pages/adding-a-provider.adoc) for dependencies, configuration mappings, build steps and exporter examples.

## Providers

| Module | Status | Purpose |
|--------|--------|---------|
| [`langfuse`](langfuse/README.md) | Available | Integrates [Langfuse](https://langfuse.com) |

## Build

```shell
./mvnw -pl providers -am install -DskipTests
```
