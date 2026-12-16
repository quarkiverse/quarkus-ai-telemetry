# Quarkus AI Telemetry Core

Part of [Quarkus AI Telemetry](../README.md).

`quarkus-ai-telemetry-core-parent` groups the two modules of the shared Quarkus extension.
Core detects optional integrations at build time. Each provider decides how to use them.
Applications add only their chosen provider.

- [Runtime](runtime/README.md) supplies extension metadata and resolves GenAI messages from OpenTelemetry attributes.
- [Deployment](deployment/README.md) supplies build items for optional integrations.

The [BOM](../bom/README.md) manages both JARs.

## Build

Run this command from the repository root to build core independently of any provider.

```shell
./mvnw -B -pl bom,core/deployment -am clean install
```
