# Core Runtime

Part of [Quarkus AI Telemetry Core](../README.md).

Provider runtime modules depend on `quarkus-ai-telemetry-core`. Its generated extension descriptor
points Quarkus to the [deployment module](../deployment/README.md) at the same version.

The extension is unlisted and declares no capabilities or beans. Core gets the OpenTelemetry API,
trace SDK and incubating semantic conventions through the optional `quarkus-opentelemetry` extension.
Applications need that extension for trace export.

`AiTelemetryConfig` maps `quarkus.ai-telemetry.otel.span-filter` at runtime.
Extend `ProviderOtelConfig` under the provider's `otel` group to inherit this `SpanFilterType` setting
for an additional exporter. It selects AI spans and their ancestors (`AI_ONLY`, the default) or all spans (`ALL`).
The TLS configuration name and `OtlpProxyOptionsConfig` stay under the provider's prefix.

Extend [`OtlpDestinationProvider`](src/main/java/io/quarkiverse/aitelemetry/core/otel/OtlpDestinationProvider.java)
and implement `createDestination` to supply an additional exporter's runtime settings.
With `quarkus.otel.sdk.disabled=true`, the creator returns a no-op `SpanProcessor` before calling
the provider or looking up Vert.x and TLS. Otherwise it creates one internal
[`OtlpSpanProcessor`](src/main/java/io/quarkiverse/aitelemetry/core/otel/OtlpSpanProcessor.java)
per destination. It delegates completed spans, flush, shutdown and close to the SDK's
`BatchSpanProcessor` with its default settings. The shared Vert.x instance stays available.
The `io.quarkiverse.aitelemetry.core.otel.processor` category identifies the registered provider
during initialization and shutdown. Check the transport category for delivery failures, since a
successful flush alone does not confirm delivery.

For HTTPS, the additional exporter's
[`OtlpHttpClientOptionsCustomizer`](src/main/java/io/quarkiverse/aitelemetry/core/otel/OtlpHttpClientOptionsCustomizer.java)
looks up the provider's TLS name, inherited from `quarkus.otel.exporter.otlp.traces.tls-configuration-name`
when omitted. An unknown name fails startup. Without a name, the customizer applies the default
TLS configuration if available. It enables SSL and ALPN even without a registry default. HTTP skips TLS lookup.

Proxy use defaults to disabled. When enabled, an explicit proxy host takes precedence over all JDK
proxy properties. Without a host, the customizer reads the destination scheme's JDK proxy settings.
The `io.quarkiverse.aitelemetry.core.otel.transport` category identifies the provider when warning
about trust-all TLS or reporting the proxy source at DEBUG. It omits connection values.

Use [`OtlpDestination.builder()`](src/main/java/io/quarkiverse/aitelemetry/core/otel/OtlpDestination.java)
to describe an additional exporter. Supply the base URI, signal path and provider configuration.
Each build snapshots the resolved settings and keeps its own immutable headers and ordered list of
[`OtlpSpanContributor`](src/main/java/io/quarkiverse/aitelemetry/core/otel/OtlpSpanContributor.java) instances.
Contributors can enrich completed spans, match additional spans or do both.
Use `safeLogTarget()` for diagnostics to omit user info, queries and fragments.

[`OtlpSpanExportPipeline`](src/main/java/io/quarkiverse/aitelemetry/core/otel/OtlpSpanExportPipeline.java)
runs contributors in registration order with the original span and a shared attributes builder for that
span and destination. Under `AI_ONLY`, it selects GenAI spans, any additional matches on the enriched
copy and their same-trace ancestors in batch order. Under `ALL`, it skips matching and sends every
enriched span. The `io.quarkiverse.aitelemetry.core.otel.filter` category reports counts at DEBUG.

If a contributor throws a runtime exception, the pipeline retains partial writes, treats a failed
match as false and continues. It summarizes the first ten failure groups per destination and batch
under `io.quarkiverse.aitelemetry.core.otel.contributors`, with one extra warning for all remaining
failed calls. DEBUG includes trace and span IDs and sanitized frames for each failure.
See [contributor diagnostics](../../docs/modules/ROOT/pages/adding-a-provider.adoc#troubleshoot-span-contributors).

[`OtlpHttpSpanExporterFactory`](src/main/java/io/quarkiverse/aitelemetry/core/otel/OtlpHttpSpanExporterFactory.java)
uses Quarkus's Vert.x sender for uncompressed OTLP protobuf requests with a ten-second timeout per attempt.
It honors `quarkus.otel.exporter.otlp.memory-mode` and falls back to `immutable-data` when the key is absent.
[`FailureLoggingSpanExporter`](src/main/java/io/quarkiverse/aitelemetry/core/otel/FailureLoggingSpanExporter.java)
observes the final result after retries. For each failed batch, core logs one warning under
`io.quarkiverse.aitelemetry.core.otel.transport` with the provider name, safe target, submitted span count
and HTTP status code or root exception type when available. Core omits response text, exception messages
and stack traces even at DEBUG. The underlying SDK and sender use their own loggers.

For Quarkus's built-in OTLP exporter, providers can extend
[`DefaultOtlpConfigBuilder`](src/main/java/io/quarkiverse/aitelemetry/core/otel/DefaultOtlpConfigBuilder.java).
On each runtime configuration build, core resolves the required connection properties before CDI starts.
If all values are present and nonblank, the provider supplies the endpoint, headers and traces protocol
in one source at ordinal 50. Applications can override each setting independently.
The `io.quarkiverse.aitelemetry.core.otel.config` category reports the source name and, at DEBUG,
which properties are missing or blank. It omits connection values.

When registered at deployment time,
[`LangChain4jTracingConfigBuilder`](src/main/java/io/quarkiverse/aitelemetry/core/langchain4j/LangChain4jTracingConfigBuilder.java)
adds a runtime configuration source at ordinal 50. It enables capture of prompts, completions,
tool arguments and tool results in Quarkus LangChain4j spans by default. Application settings
can override each default independently. Every exporter receiving those spans can see the captured content.

Providers that use OpenTelemetry can pass the original span attributes to
[`GenAiMessageAttributes`](src/main/java/io/quarkiverse/aitelemetry/core/otel/GenAiMessageAttributes.java).
`resolveInput` and `resolveOutput` return `Optional<Value<?>>` independently. Each provider decides how
to render structured values and strings.

[`AiSpanFilter`](src/main/java/io/quarkiverse/aitelemetry/core/otel/AiSpanFilter.java) selects spans with
a `gen_ai.*` attribute other than `gen_ai.conversation.id`. Providers can pass an additional predicate to
`filterWithAncestors` to include their own matches. Both overloads include ancestors from the same trace
and batch, returning each selected span once in batch order.

See [Adding a Provider](../../docs/modules/ROOT/pages/adding-a-provider.adoc) for optional dependencies,
tracing checks and examples of message rendering and span selection.
