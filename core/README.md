# Quarkus AI Telemetry Core

Part of [Quarkus AI Telemetry](../README.md).

`quarkus-ai-telemetry-core-parent` groups the two modules of the shared Quarkus extension.
Core detects optional integrations and defines shared defaults under `quarkus.ai-telemetry.*`.
Applications get core and ArC (Quarkus CDI) through their chosen provider. Add `io.quarkus:quarkus-opentelemetry` for trace export.
Each provider decides which defaults to adopt.
Langfuse inherits Dev Services enablement and sharing as well as the trace export preference (`quarkus.ai-telemetry.otel.enabled`).
Each provider decides how to render messages and which additional spans to match.
For additional exporters, providers extend `OtlpDestinationProvider` to describe the destination.
Core batches completed spans, enriches each destination's copy and applies its span filter.

- [Runtime](runtime/README.md) supplies extension metadata, the span filter default, provider OTLP settings and configuration builders for the built-in OTLP exporter and LangChain4j capture. Providers can describe additional OTLP destinations and register span contributors for each one. Core supplies the Vert.x HTTP transport and reports failed batches per destination. It also resolves GenAI messages and selects AI spans with their ancestors.
- [Deployment](deployment/README.md) supplies build-time defaults including the export target, registers the chosen export routes and shared conversation ID propagation, coordinates Dev Services and exposes build items for optional integrations.

The [BOM](../bom/README.md) manages both JARs.

## Build

Run this command from the repository root to build core independently of any provider.

```shell
./mvnw -B -pl bom,core/deployment -am clean install
```
