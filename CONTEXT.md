# Quarkus AI Telemetry — Project Context

## Purpose

`quarkus-ai-telemetry` hosts Quarkus extensions for AI observability, tracing and evaluation. Each observability platform is a *provider*: one extension, one configuration prefix and one documentation section per platform. The project is the umbrella for all of them; the parent issue for generalizing it from a Langfuse-only extension is [#123](https://github.com/quarkiverse/quarkus-ai-telemetry/issues/123).

## Providers

| Provider  | Status    | Context                                                  | README                                         | Documentation                                         |
|-----------|-----------|----------------------------------------------------------|------------------------------------------------|-------------------------------------------------------|
| Langfuse  | Available | [`providers/langfuse/CONTEXT.md`](providers/langfuse/CONTEXT.md) | [`providers/langfuse/README.md`](providers/langfuse/README.md) | [`docs/modules/ROOT/pages/langfuse`](docs/modules/ROOT/pages/langfuse/index.adoc) |
| LangSmith | Planned   | —                                                        | —                                              | —                                                     |
| Arize     | Planned   | —                                                        | —                                              | —                                                     |

## Naming

The project was renamed from `quarkus-langfuse` to `quarkus-ai-telemetry` in [#127](https://github.com/quarkiverse/quarkus-ai-telemetry/issues/127): the repository, groupId (`io.quarkiverse.langfuse` → `io.quarkiverse.aitelemetry`), artifact names (`quarkus-langfuse*` → `quarkus-ai-telemetry-langfuse*`), config prefix (`quarkus.langfuse.*` → `quarkus.ai-telemetry.langfuse.*`), Java packages (`io.quarkiverse.langfuse.*` → `io.quarkiverse.aitelemetry.langfuse.*`) and capability (`io.quarkiverse.langfuse` → `io.quarkiverse.aitelemetry.langfuse`; the old capability is still provided, deprecated) all changed. Class names and feature names did not. Releases up to 0.10.0 were published under the old coordinates.

## Module Layout

```
quarkus-ai-telemetry-parent/
├── bom                              # quarkus-ai-telemetry-bom (parentless; manages the runtime and deployment artifacts)
├── core/                            # quarkus-ai-telemetry-core-parent
│   ├── runtime                      # quarkus-ai-telemetry-core (extension metadata, OTLP settings and destinations, GenAI message handling and AI span filtering)
│   └── deployment                   # quarkus-ai-telemetry-core-deployment (build-time defaults and detection)
├── providers/                       # quarkus-ai-telemetry-providers-parent
│   └── <provider>/                  # quarkus-ai-telemetry-<provider>-parent (today: langfuse)
├── langfuse-legacy-bridge/          # Legacy coordinates for quarkus update
├── migration                        # quarkus-ai-telemetry-migration (OpenRewrite recipe for legacy and current Langfuse users)
├── integration-tests/               # quarkus-ai-telemetry-integration-tests
│   └── providers/                   # quarkus-ai-telemetry-integration-tests-providers
│       └── <provider>/              # quarkus-ai-telemetry-integration-tests-<provider> (shared IT config)
└── docs                             # Antora reference docs, one folder per provider in ROOT (docs profile only)
```

The [core](core/README.md) and [provider](providers/README.md) module READMEs describe each module and link to its parent. See the [Langfuse context](providers/langfuse/CONTEXT.md) for the provider's client, Testcontainers, runtime and deployment modules.

## Shared Core

Each provider depends on [core runtime](core/runtime/README.md) and its build processor depends on [core deployment](core/deployment/README.md). Applications get core transitively through their provider, with no new settings or dependencies to declare.

Core reports OpenTelemetry availability and build-time tracing state separately from Quarkus LangChain4j availability. Providers consume optional build items and apply their own configuration. Langfuse requests capture defaults whenever it enables trace export. Core checks LangChain4j availability, so export works without LangChain4j.

At runtime, `GenAiMessageAttributes` resolves input and output from the original OpenTelemetry span attributes. `AiSpanFilter` selects GenAI spans, any additional provider matches and their ancestors in the current batch. Providers own message rendering, additional matching rules and destination settings.

## Configuration Ownership

Core maps `quarkus.ai-telemetry.*` without requiring credentials, a provider or either optional integration.
Providers [inherit individual defaults](docs/modules/ROOT/pages/adding-a-provider.adoc) through same-phase property expressions.
An explicit provider value wins over a shared value, which in turn wins over the built-in default.
Langfuse inherits the Dev Services flags independently through `ProviderDevServicesConfig`. It also inherits `quarkus.ai-telemetry.otel.enabled` for both export targets. It inherits the shared export target at build time and span filter at runtime.

- At build time, `AiTelemetryBuildTimeConfig` supplies Dev Services enablement and sharing, trace export enablement and the default `ExportTarget`. Providers can inherit `otel.export-target` independently of `otel.enabled`. Quarkus can still disable Dev Services or tracing independently.
- Providers produce one `ProviderOtlpExporterBuildItem` with their effective preference. Core checks tracing availability, rejects competing active default exporters and registers one start-only processor for conversation ID propagation unless `quarkus.ai-telemetry.otel.propagate-conversation-id=false`. An explicit span ID attribute takes precedence over baggage.
- Providers register Dev Services through `ProviderDevServicesBuildItem`. In dev and test modes with Quarkus Dev Services enabled, core registers features and checks each provider's effective enablement, application connection property and container runtime availability in order.
- Only eligible providers run their discovery callback. The shared flag controls label lookup in dev mode. Providers handle Compose discovery separately and Quarkus manages reuse on reload.
- At runtime, `AiTelemetryConfig` supplies the span filter. The shared pipeline handles selection for additional exporters. Langfuse supplies a contributor to that pipeline.
- Providers can extend `DefaultOtlpConfigBuilder` to supply defaults for Quarkus's built-in OTLP exporter. Core resolves the required connection properties at runtime. A complete connection supplies the endpoint, headers and traces protocol at ordinal 50.
- For an additional exporter, `OtlpDestination` snapshots the provider's runtime settings and keeps its headers and ordered `OtlpSpanContributor` registrations local to that destination. The provider supplies the base URI and signal path separately. Core's internal `OtlpHttpClientOptionsCustomizer` uses the destination to select HTTPS trust settings and an optional proxy for the Vert.x client.
- Providers extend `OtlpDestinationProvider` and implement only `createDestination`. The final ArC creator checks SDK disablement before resolving the destination or transport. It reads `providerName` from the synthetic bean parameters. Each active `OtlpSpanProcessor` delegates completed spans and lifecycle operations to its own SDK `BatchSpanProcessor`. Keep span-start behavior separate.
- `OtlpHttpSpanExporterFactory` builds the additional exporter's HTTP transport with Quarkus's Vert.x sender. Keep `FailureLoggingSpanExporter` directly around that transport so it counts only submitted spans and reports the final result after retries. The extension logs the provider, safe target and HTTP code or root exception type under `io.quarkiverse.aitelemetry.core.otel.transport`.
- `OtlpSpanExportPipeline` wraps the transport once per destination. Each contributor sees the original span during enrichment and the completed copy during matching. Keep `SpanContributionFailures` local to each export call so destinations and batches never share warning counts. Report summaries before skipping an empty selection.
- The build-time `langchain4j.tracing.defaults-enabled` switch applies across the application. Core collects `LangChain4jTracingDefaultsRequestBuildItem` requests and registers at most one capture source. It does not recheck the shared export preference because a provider can explicitly opt in. Explicit LangChain4j settings take precedence.

Keep connection details, credentials, ingestion endpoints, Dev Services names and API operation limits with the provider. They identify a destination, discovery label or API contract.
Langfuse's connect and read timeouts each fall back to its one-minute client timeout. Share these settings only when another client uses the same semantics and fallback rules.
Request and response logging and pretty printing depend on which bodies the client exposes and how it formats them.
Providers can extend `ProviderOtelConfig` to inherit the span filter and configure TLS and proxy options under their own prefix. Only the TLS name falls back to the Quarkus OTLP traces exporter. Langfuse retains its own transport settings.

There is no `quarkus.ai-telemetry.enabled` switch. Disabling automatic export and capture defaults would still leave CDI clients and operations available for API calls. They need a base URL and project keys, which Dev Services can supply independently.
Disabling a whole provider would also skip Dev Services and credential validation and remove the beans, potentially breaking existing injection points. Keep separate controls until a use case establishes which behavior applications need.

## Baseline

There is a single baseline for the whole tree: `quarkus.version` in the parent POM (Quarkus 4, which requires Java 21; the CI matrix covers 21 and 25). [`.github/quarkus-ecosystem-test`](.github/quarkus-ecosystem-test) overrides it to build against Quarkus `main` in the nightly [Quarkus ecosystem CI workflow](https://github.com/quarkiverse/quarkus-ai-telemetry/actions/workflows/quarkus-snapshot.yaml). Provider-specific compatibility (for example, the Langfuse server version) is in the provider's CONTEXT.md.

## Conventions

- **One extension per provider** — `quarkus-ai-telemetry-<provider>` (runtime) and `quarkus-ai-telemetry-<provider>-deployment`, under the shared groupId `io.quarkiverse.aitelemetry`.
- **Configuration prefix** — `quarkus.ai-telemetry.<provider>.*`.
- **Packages and capability** — `io.quarkiverse.aitelemetry.<provider>`.
- **BOM** — `quarkus-ai-telemetry-bom` manages only published artifacts; modules that are embedded in the runtime or deployment JAR set `maven.deploy.skip` and stay out of it.
- **Integration tests** — `integration-tests/providers/<provider>/`, one module per classpath combination that needs its own test.
- **Documentation** — each provider owns its README, CONTEXT.md and a folder of Antora pages (`pages/<provider>/`) plus a nav fragment, so adding a provider only adds files. The site navigation is generated from the fragments.

## Adding a Provider

The canonical checklist is the Antora page [Adding a Provider](docs/modules/ROOT/pages/adding-a-provider.adoc). In short: the `providers/<name>` module tree, the BOM entry, `quarkus-extension.yaml`, the `integration-tests/providers/<name>` folder, a README for every module, a provider README and CONTEXT.md, Antora pages under `docs/modules/ROOT/pages/<name>/` with a nav fragment in `docs/modules/ROOT/partials/nav/<name>.adoc` (then regenerate and commit `nav.adoc`), the provider tables (overview, root README, this file) and the CI workflows. Keep that page as the single source of truth and link to it rather than copying it.

## Recent History

| Commit | PR | Description |
|--------|----|-------------|
| | [#124](https://github.com/quarkiverse/quarkus-ai-telemetry/issues/124) | Restructure the documentation around providers — a single Antora module with `pages/<provider>/` folders and a generated, alphabetical `Providers` navigation (`docs/modules/ROOT/pages/langfuse`) with a provider-neutral overview, umbrella `README.md` and `CONTEXT.md`, Langfuse content moved to `providers/langfuse`, a README for every Maven module |
| | [#127](https://github.com/quarkiverse/quarkus-ai-telemetry/issues/127) | Rename to `quarkus-ai-telemetry` — new groupId `io.quarkiverse.aitelemetry`, `quarkus-ai-telemetry-langfuse*` artifacts under `providers/langfuse`, ITs under `integration-tests/providers/langfuse`, new `quarkus-ai-telemetry-bom`, config prefix `quarkus.ai-telemetry.langfuse.*`, Java packages and capability `io.quarkiverse.langfuse` → `io.quarkiverse.aitelemetry.langfuse` (old capability still provided, deprecated) |
| | [#149](https://github.com/quarkiverse/quarkus-langfuse/issues/149) | Move the baseline to Quarkus 4.0.1 / Java 21 / Jackson 3 — deleted the three `runtime-compat-*` modules, the exporter-factory SPI and its build-time detection, the `quarkus4` profile and the `build-quarkus4` CI job |
| | [#165](https://github.com/quarkiverse/quarkus-langfuse/pull/165) | Make the Quarkus ecosystem CI build green again — version-agnostic TLS unit test, Quarkus 4 pins refreshed to 4.0.0.Beta2 / LangChain4j 2.0.0.Beta2, new `quarkus4` profile and `build-quarkus4` PR CI job, native `ObjectMapperHolder` workaround |
| `0bb7e56` | [#152](https://github.com/quarkiverse/quarkus-langfuse/pull/152) | Make the build work against Quarkus 4 (Jackson 3, Vert.x 5) — renamed compat modules, added Jackson 3 mixins, fixed OTel sampler |
| `df7822c` | [#150](https://github.com/quarkiverse/quarkus-langfuse/pull/150) | Support both Quarkus 3 and Quarkus 4 OTel HttpExporter packages via SPI |
| `cf3d666` | [#147](https://github.com/quarkiverse/quarkus-langfuse/pull/147) | Release 0.9.0 |
| `f69e4bb` | [#121](https://github.com/quarkiverse/quarkus-langfuse/pull/121) | Drop split OTel support (Quarkus 3.40 LTS baseline unified the OTel packages) |
| `91e0559` | [#142](https://github.com/quarkiverse/quarkus-langfuse/pull/142) | Refresh generated client against updated Langfuse OpenAPI spec |
| `ed3a716` | [#144](https://github.com/quarkiverse/quarkus-langfuse/pull/144) | Pin default Langfuse images to spec's server release |
