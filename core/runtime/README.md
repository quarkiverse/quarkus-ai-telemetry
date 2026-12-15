# Core Runtime

Part of [Quarkus AI Telemetry Core](../README.md).

Provider runtime modules depend on `quarkus-ai-telemetry-core`. Its generated extension descriptor
points Quarkus to the [deployment module](../deployment/README.md) at the same version.

The extension is unlisted and declares no capabilities or beans.
`AiTelemetryConfig` maps `quarkus.ai-telemetry.otel.span-filter` at runtime.
Providers can inherit this `SpanFilterType` setting to select AI spans and their ancestors (`AI_ONLY`, the default)
or all spans (`ALL`). Each provider implements its own filtering.
