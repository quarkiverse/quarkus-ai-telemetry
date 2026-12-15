# Quarkus AI Telemetry Core

Part of [Quarkus AI Telemetry](../README.md).

`quarkus-ai-telemetry-core-parent` groups the two modules of the shared Quarkus extension.
Core detects optional integrations and defines shared defaults under `quarkus.ai-telemetry.*`.
Applications add only their chosen provider. Each provider decides which defaults to adopt.
Langfuse still uses its own settings.

- [Runtime](runtime/README.md) supplies the extension metadata and span filter default.
- [Deployment](deployment/README.md) supplies build-time defaults and build items for optional integrations.

The [BOM](../bom/README.md) manages both JARs.

## Build

Run this command from the repository root to build core independently of any provider.

```shell
./mvnw -B -pl bom,core/deployment -am clean install
```
