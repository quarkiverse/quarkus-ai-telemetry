# Core Deployment

Part of [Quarkus AI Telemetry Core](../README.md).

Provider deployment modules depend on `quarkus-ai-telemetry-core-deployment` to share build-time
detection of optional integrations. The corresponding provider runtime modules depend on
[core runtime](../runtime/README.md).

`AiTelemetryBuildTimeConfig` defines defaults for Dev Services startup, container sharing and trace export.
Providers that adopt the application-wide LangChain4j preference check it before supplying capture defaults.
These settings leave detection unchanged. See [Adding a Provider](../../docs/modules/ROOT/pages/adding-a-provider.adoc)
for examples of inheriting defaults and checking the application-wide preference.

Inject each conditional build item as `Optional<T>` in the provider's `@BuildStep` method.
The step can still run when the optional is empty. Check for the item before registering behavior
that requires the integration.

## OpenTelemetry

Core produces `OpenTelemetryAvailableBuildItem` when Quarkus supplies `OpenTelemetrySdkBuildItem`.
The optional is empty when the OpenTelemetry extension is absent or `quarkus.otel.enabled=false`.
With OpenTelemetry enabled, `quarkus.otel.traces.enabled=false` leaves the item present and
`isTracingEnabled()` returns `false`.
Disabling the SDK at runtime with `quarkus.otel.sdk.disabled=true` leaves the build-time flag unchanged.

## Quarkus LangChain4j

Core produces `LangChain4jAvailableBuildItem` when the combined index contains the
`io.quarkiverse.langchain4j.RegisterAiService` annotation type. The marker is present even if the
application declares no AI services. Detection is independent of OpenTelemetry and its tracing settings.
