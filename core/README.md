# Quarkus AI Telemetry Core

Part of [Quarkus AI Telemetry](../README.md).

`quarkus-ai-telemetry-core-parent` groups the two modules of the shared Quarkus extension.
Core detects optional integrations and defines shared defaults under `quarkus.ai-telemetry.*`.
Applications add only their chosen provider. Each provider decides which defaults to adopt.
Langfuse inherits the trace export preference (`quarkus.ai-telemetry.otel.enabled`).
Each provider decides how to render messages, which additional spans to match and when to filter.

- [Runtime](runtime/README.md) supplies extension metadata, the span filter default and a configuration builder for LangChain4j capture defaults. It also resolves GenAI messages and selects AI spans with their ancestors.
- [Deployment](deployment/README.md) supplies build-time defaults, Dev Services activation checks and build items for optional integrations.

The [BOM](../bom/README.md) manages both JARs.

## Build

Run this command from the repository root to build core independently of any provider.

```shell
./mvnw -B -pl bom,core/deployment -am clean install
```
