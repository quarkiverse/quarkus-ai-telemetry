# Core Runtime

Part of [Quarkus AI Telemetry Core](../README.md).

Provider runtime modules depend on `quarkus-ai-telemetry-core`. Its generated extension descriptor
points Quarkus to the [deployment module](../deployment/README.md) at the same version.

The extension is unlisted and declares no capabilities, beans or configuration. OpenTelemetry remains optional.

Providers that use OpenTelemetry can pass the original span attributes to
[`GenAiMessageAttributes`](src/main/java/io/quarkiverse/aitelemetry/core/otel/GenAiMessageAttributes.java).
`resolveInput` and `resolveOutput` return `Optional<Value<?>>` independently. Each provider decides how
to render structured values and strings.
