# Langfuse Provider — Context

Langfuse-specific context for the `providers/langfuse` provider of Quarkus AI Telemetry. Project-wide context (naming, module layout, conventions, history) is in the [root CONTEXT.md](../../CONTEXT.md). See also the [provider README](README.md).

## Purpose

`quarkus-ai-telemetry-langfuse` integrates [Langfuse](https://langfuse.com/) — an open-source LLM observability platform — into Quarkus applications. It provides:

- A fully generated REST client against the Langfuse OpenAPI spec
- A higher-level operations API ([`LangfuseOperations`](runtime/src/main/java/io/quarkiverse/aitelemetry/langfuse/api/LangfuseOperations.java) / [`AsyncLangfuseOperations`](runtime/src/main/java/io/quarkiverse/aitelemetry/langfuse/api/AsyncLangfuseOperations.java)) built on Jakarta REST Client and Mutiny
- Span export to Langfuse when OpenTelemetry tracing and the Langfuse integration are enabled
- Requests for shared Quarkus LangChain4j capture defaults when Langfuse tracing is enabled
- [Dev Services](README.md#dev-services) for Langfuse discovery and startup in dev and test modes

## Module Layout

```
providers/langfuse/                  # quarkus-ai-telemetry-langfuse-parent
├── client                           # quarkus-ai-telemetry-langfuse-client: generated Langfuse API + models (from OpenAPI spec)
├── testcontainers                   # quarkus-ai-telemetry-langfuse-testcontainers: LangfuseContainer helper
├── runtime                          # quarkus-ai-telemetry-langfuse: extension runtime (CDI beans, config, ops API)
└── deployment                       # quarkus-ai-telemetry-langfuse-deployment: Quarkus build-time processor
```

The runtime and deployment modules depend on their [core](../../core/README.md) counterparts. Applications get core transitively through Langfuse and need no new configuration.

The [integration tests](../../integration-tests/providers/langfuse/README.md) cover three applications (`api`, `otel-no-lc4j`, `no-otel-no-lc4j`). The [Langfuse documentation](../../docs/modules/ROOT/pages/langfuse/index.adoc) lives in the Antora ROOT module.

### `providers/langfuse/client` — API + models

Generated from the Langfuse v4 OpenAPI spec ([`providers/langfuse/client/src/main/openapi/langfuse.yml`](client/src/main/openapi/langfuse.yml)) using openapi-generator. It produces:

- **Models**: POJOs in `io.quarkiverse.aitelemetry.langfuse.api.model` with builders, bean validation annotations, and JSPECIFY nullability markers
- **API interfaces**: Sync and async interfaces in `io.quarkiverse.aitelemetry.langfuse.api`, split into per-endpoint subpackages (for example, `scores` and `trace`)
- **ServiceLoader SPI**: [`LangfuseApiBuilderFactory`](client/src/main/java/io/quarkiverse/aitelemetry/langfuse/api/spi/LangfuseApiBuilderFactory.java) (in `io.quarkiverse.aitelemetry.langfuse.api.spi`) so downstream frameworks can plug in their own HTTP client

The client module ([`pom.xml`](client/pom.xml)) declares **Jackson 3** (`tools.jackson.core:jackson-databind`) as a `provided` dependency, with the version managed by `quarkus-bom` so the generated models compile against the same Jackson the extension runs on. The generator is configured with `useJackson3=true`; the only `com.fasterxml.jackson` package left in the generated code is `com.fasterxml.jackson.annotation`, which Jackson 3 still uses for its annotations.

Maven builds the client as a separate module and embeds its compiled classes in the published extension runtime JAR.

### `providers/langfuse/testcontainers`

A lightweight [`LangfuseContainer`](testcontainers/src/main/java/io/quarkiverse/aitelemetry/langfuse/testcontainers/LangfuseContainer.java) Testcontainers wrapper (PostgreSQL, ClickHouse, MinIO, Redis). The extension embeds its classes in the deployment JAR for Dev Services.

### Dev Services

The [deployment processor](deployment/README.md) registers `LangfuseConfig.BASE_URL_KEY` with core. Langfuse owns the service name, label and Compose lookups, stack initialization and dashboard link.
For a discovered service, only the dashboard link belongs on the static result. Quarkus carries static settings across reloads, so the processor supplies the connection and credentials only for the current discovery.

### Quarkus 4 only

The extension targets a single Quarkus line. Between Quarkus 3.x and 4.x three binary-incompatible changes forced a
three-module compatibility layer (`runtime-compat-spi`, `runtime-compat-quarkus3`, `runtime-compat-quarkus4`) that
selected an implementation at build time: Jackson 2 (`com.fasterxml.jackson.*`) vs Jackson 3 (`tools.jackson.*`), the
relocation of OTel `HttpExporter` to `io.opentelemetry.exporter.otlp.internal`, and Vert.x 4 vs 5. With Quarkus 4 as
the baseline all three resolve to one answer, so the layer and its build-time detection are gone:

- the mixin is a single [`ChatMessageWithPlaceholdersMixin`](runtime/src/main/java/io/quarkiverse/aitelemetry/langfuse/jackson/ChatMessageWithPlaceholdersMixin.java)
  in `runtime`, indexed automatically because it lives in the extension runtime artifact
- [Core runtime](../../core/runtime/README.md) builds the OTLP HTTP exporter directly using the Vert.x sender supplied by Quarkus

History of the layer, for anyone tracing why the code looked the way it did: [PR #150](https://github.com/quarkiverse/quarkus-langfuse/pull/150) (dual OTel package support), [PR #152](https://github.com/quarkiverse/quarkus-langfuse/pull/152) (module rename, Jackson 3 mixins), [issue #149](https://github.com/quarkiverse/quarkus-langfuse/issues/149) (removal).

### `providers/langfuse/runtime`

The Quarkus extension runtime ([`providers/langfuse/runtime/pom.xml`](runtime/pom.xml)). It contains:

- CDI bean factories for `LangfuseApi`, [`QuarkusLangfuseClient`](runtime/src/main/java/io/quarkiverse/aitelemetry/langfuse/client/QuarkusLangfuseClient.java), and async clients
- The higher-level [`LangfuseOperations`](runtime/src/main/java/io/quarkiverse/aitelemetry/langfuse/api/LangfuseOperations.java) / [`AsyncLangfuseOperations`](runtime/src/main/java/io/quarkiverse/aitelemetry/langfuse/api/AsyncLangfuseOperations.java) API (wraps the raw client with fluent builders, pagination, cursor APIs, and batch delete)
- The ArC [`BeanCreator`](https://javadoc.io/doc/io.quarkus.arc/arc/latest/io/quarkus/arc/BeanCreator.html) implementations behind the synthetic beans the deployment module registers: [`QuarkusLangfuseClientCreator`](runtime/src/main/java/io/quarkiverse/aitelemetry/langfuse/runtime/QuarkusLangfuseClientCreator.java), [`QuarkusLangfuseAsyncClientCreator`](runtime/src/main/java/io/quarkiverse/aitelemetry/langfuse/runtime/QuarkusLangfuseAsyncClientCreator.java), [`LangfuseApiCreator`](runtime/src/main/java/io/quarkiverse/aitelemetry/langfuse/runtime/LangfuseApiCreator.java) and [`LangfuseOtlpDestinationProvider`](runtime/src/main/java/io/quarkiverse/aitelemetry/langfuse/otel/LangfuseOtlpDestinationProvider.java). Each takes everything it needs from `SyntheticCreationalContext#getInjectedReference`, so there is no bytecode recorder in the extension — see [issue #194](https://github.com/quarkiverse/quarkus-langfuse/issues/194) for why the deprecated `@Recorder`/`RuntimeValue` wiring was dropped
- Jackson mixin wiring via the unpacked `quarkus-ai-telemetry-langfuse-client` models
- [`LangfuseErrorBodies`](runtime/src/main/java/io/quarkiverse/aitelemetry/langfuse/client/jaxrs/LangfuseErrorBodies.java) — error body parsing using Vert.x `JsonObject`, which avoids pulling a JSON mapper into the exception path
- [`LangfuseOtelConfigBuilder`](runtime/src/main/java/io/quarkiverse/aitelemetry/langfuse/otel/LangfuseOtelConfigBuilder.java) supplies endpoint, authentication and protocol defaults for the built-in exporter.
- [`LangfuseOtlpDestinationProvider`](runtime/src/main/java/io/quarkiverse/aitelemetry/langfuse/otel/LangfuseOtlpDestinationProvider.java) supplies the additional exporter's base URI, signal path, headers and settings. Both routes use UTF-8 Basic credentials.
- [`LangfuseSpanContributor`](runtime/src/main/java/io/quarkiverse/aitelemetry/langfuse/otel/LangfuseSpanContributor.java) writes the environment, input and output to the destination copy. It matches `langfuse.observation.*` in addition to the core GenAI rule. Core selects same-batch ancestors and skips selection under `span-filter=ALL`.

`export-target=DEFAULT_EXPORTER` bypasses enrichment and filtering. On both routes core can copy the conversation ID from parent baggage if the span has none at start.
See [Trace Enrichment](../../docs/modules/ROOT/pages/langfuse/opentelemetry.adoc#trace-enrichment) for system instructions and legacy fallbacks.

### `providers/langfuse/deployment`

The Quarkus build-time processor ([`providers/langfuse/deployment/src/main/java/io/quarkiverse/aitelemetry/langfuse/deployment/LangfuseProcessor.java`](deployment/src/main/java/io/quarkiverse/aitelemetry/langfuse/deployment/LangfuseProcessor.java)), a `@BuildStep` class that:

- Registers synthetic CDI beans for the client and API, each backed by a runtime-module `BeanCreator` and reserved with
  priority `0` so an application-supplied bean of the same type wins
- Registers the [`LangfuseApiBuilderFactory`](client/src/main/java/io/quarkiverse/aitelemetry/langfuse/api/spi/LangfuseApiBuilderFactory.java) ServiceLoader provider for native image
- Contributes a single `ProviderOtlpExporterBuildItem` with the effective preference, chosen target and capture request. Core owns registration, lifecycle and capture aggregation.

Quarkus indexes the generated client classes and Jackson mixin as part of the extension runtime JAR.

## Compatibility Matrix

| Extension version         | Quarkus  | Langchain4j | Java |
|---------------------------|----------|-------------|------|
| main (0.10.0, unreleased) | 4.0.1    | 2.0.0       | 21+  |
| 0.9.3 (latest)            | 3.40.1.2 | 1.15.1      | 17+  |

The 0.9.x line is the last to support Quarkus 3 and Java 17; 0.10.0 and every later release target Quarkus 4 only and require Java 21 or later.

There is a single baseline: `quarkus.version` in the parent POM. The `quarkus.baseline.version` / `quarkus4.version` / `quarkus4-langchain4j.version` properties, the `quarkus4` Maven profile and the `build-quarkus4` CI job all existed to build the tree twice and are gone — the ordinary `build` and `native-build` jobs in [`.github/workflows/build.yml`](../../.github/workflows/build.yml) are now the Quarkus 4 signal. [`.github/quarkus-ecosystem-test`](../../.github/quarkus-ecosystem-test) still overrides `quarkus.version` directly to build against Quarkus `main` nightly.

Java 21 is the floor because Quarkus 4 requires it; the CI matrix covers 21 and 25.

## Client design history

The client module separates the generated endpoint interfaces from the Quarkus HTTP implementation through a ServiceLoader SPI. The design follows the API and transport split proposed in [langfuse-java PR #36](https://github.com/langfuse/langfuse-java/pull/36).

## Nightly Snapshot Build Status

The [Quarkus ecosystem CI workflow](https://github.com/quarkiverse/quarkus-ai-telemetry/actions/workflows/quarkus-snapshot.yaml) (`quarkus-snapshot.yaml`) runs nightly against Quarkus `main` via the [`quarkiversebot`](https://github.com/apps/quarkusbot). Two causes of long-running failures have been resolved:

1. **The `TlsConfiguration` split.** Quarkus 4 removed `TlsConfiguration.getSSLOptions()` in favour of `getServerSSLOptions()` / `getClientSSLOptions()`, and `LangfuseHttpClientOptionsCustomizerTests` stubbed the Quarkus 3 shape, so the build stopped at compiling `runtime`'s test sources. Production code was never affected. With Quarkus 4 as the only target the test names the Quarkus 4 members directly — see the TLS entry under [Key Design Decisions](#key-design-decisions).

2. **LangChain4j `OpenAiRestApi$ObjectMapperHolder` initialised at build time.** The native image build of `integration-tests/langfuse-api-tests` (now `integration-tests/providers/langfuse/api`) failed because `OpenAiRestApi` is registered for reflection, which on the Quarkus 4 line pulls in all nest members and so initialises the holder at build time, where `Arc.container()` is still null. This needed a `quarkus.native.additional-build-args=--initialize-at-run-time=...` workaround. Fixed upstream in [quarkus-langchain4j#3173](https://github.com/quarkiverse/quarkus-langchain4j/pull/3173) (merged 2026-11-13, released in LangChain4j 2.0.0), so the property is gone — the native build of that module is green without it. [quarkusio/quarkus#58088](https://github.com/quarkusio/quarkus/issues/58088), which asks whether a nest-member reflection *query* registration should imply type reachability at all, is still open but no longer affects this extension.

Note that `quarkus.native.additional-build-args` is a single comma-separated value, so if anything else ever needs a native build arg in that module it must join one line rather than add a second.


## Key Design Decisions

- **API/client decoupling via ServiceLoader** — follows the pattern established in `langfuse-java` PR #36 and the docling-java project: models and API interfaces in the client module, HTTP transport in the runtime module.
- **Jakarta RS at the transport boundary** — Quarkus supplies `quarkus-rest-client-jackson` (Jakarta REST Client) as the default HTTP implementation; the API layer has no HTTP dependency.
- **Optional OpenTelemetry and Quarkus LangChain4j** — [Core](../../core/deployment/README.md) detects each independently. The client and operations beans work without either extension. Langfuse can export spans without LangChain4j.
- **Generated models, hand-coded operations** — the REST client is auto-generated from OpenAPI, but the higher-level API (`LangfuseOperations`) and the Quarkus integration (Dev Services, OTel exporter, config) are hand-written.
- The client templates generate Jackson 3 builder bindings and serializers and deserializers for `oneOf` and `anyOf` models. For dashboard widget reads, the generator uses Langfuse’s `invalid` flag to select the response type and reads `definition.kind` to distinguish markdown from multi-query widgets. Classic widgets can have a null `definition`. The Quarkus runtime registers `ChatMessageWithPlaceholdersMixin` to distinguish chat messages from placeholders.
- **OTLP HTTP transport** — Core applies the destination's HTTPS trust settings and proxy selection and reports failed batches under `io.quarkiverse.aitelemetry.core.otel.transport`. The [HTTPS tests](deployment/src/test/java/io/quarkiverse/aitelemetry/langfuse/deployment/otel/BaseHttpsSpanExportTests.java) cover named, inherited and default trust.
