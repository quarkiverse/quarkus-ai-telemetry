# Core Deployment

Part of [Quarkus AI Telemetry Core](../README.md).

Provider deployment modules depend on `quarkus-ai-telemetry-core-deployment` to share build-time
detection of optional integrations. The corresponding provider runtime modules depend on
[core runtime](../runtime/README.md).

`AiTelemetryBuildTimeConfig` defines defaults for Dev Services startup, label lookup in dev mode and trace export.
These settings leave detection unchanged. Extend `ProviderDevServicesConfig` in the provider's
`devservices` group to inherit both Dev Services flags. Override `serviceName()` with the provider's
own `@WithDefault`. See [Adding a Provider](../../docs/modules/ROOT/pages/adding-a-provider.adoc)
for an example.

## Dev Services

Return one `ProviderDevServicesBuildItem` from your provider's build step. Supply the feature name,
the mapped Dev Services group, the full name of the client's endpoint property and a lazy discovery callback.
Keep locator calls, container settings and construction of the Quarkus service result in the callback.

Core consumes these registrations in dev and test modes when Quarkus enables Dev Services.
It registers each feature separately from its service result. For each provider, core checks
enablement, the application connection and runtime availability in order. Only eligible providers
run discovery. A configured connection for one provider leaves the others free to start.

## Optional integrations

Inject each conditional build item as `Optional<T>` in the provider's `@BuildStep` method.
The step can still run when the optional is empty. Check for the item before registering behavior
that requires the integration.

## OpenTelemetry

Providers can inherit `quarkus.ai-telemetry.otel.export-target` at build time independently of `otel.enabled`.
The default `ADDITIONAL_EXPORTER` adds a dedicated exporter alongside the application's exporters.
`DEFAULT_EXPORTER` selects the built-in Quarkus OTLP exporter for one active provider.

Core produces `OpenTelemetryAvailableBuildItem` when Quarkus supplies `OpenTelemetrySdkBuildItem`.
The optional is empty when the OpenTelemetry extension is absent or `quarkus.otel.enabled=false`.
With OpenTelemetry enabled, `quarkus.otel.traces.enabled=false` leaves the item present and
`isTracingEnabled()` returns `false`.
Disabling the SDK at runtime with `quarkus.otel.sdk.disabled=true` leaves the build-time flag unchanged.

## Quarkus LangChain4j

Core produces `LangChain4jAvailableBuildItem` when the combined index contains the
`io.quarkiverse.langchain4j.RegisterAiService` annotation type. The marker is present even if the
application declares no AI services. Detection is independent of OpenTelemetry and its tracing settings.

Produce a [`ProviderOtlpExporterBuildItem`](src/main/java/io/quarkiverse/aitelemetry/core/deployment/ProviderOtlpExporterBuildItem.java) for each provider.
Use `defaultExporter()` with a configuration builder or `additionalExporter()` with a destination provider.
Core rejects competing active defaults, registers a processor per additional destination and, by default,
one conversation ID processor across both targets. Disable the latter with
`quarkus.ai-telemetry.otel.propagate-conversation-id=false` at build time.

To request [capture defaults](../runtime/README.md), set `requestLangChain4jTracingDefaults(true)`
on the exporter builder. Core produces one `LangChain4jTracingDefaultsRequestBuildItem`
per active opt-in and accepts independent requests from other integrations.
Core registers `LangChain4jTracingConfigBuilder` once for all requests when Quarkus LangChain4j
is present, OpenTelemetry tracing is enabled and
`quarkus.ai-telemetry.langchain4j.tracing.defaults-enabled` is true.
With no requests, core leaves capture settings alone.
