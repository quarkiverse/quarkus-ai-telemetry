[![Version](https://img.shields.io/maven-central/v/io.quarkiverse.aitelemetry/quarkus-ai-telemetry-langfuse?logo=apache-maven&style=flat-square)](https://central.sonatype.com/artifact/io.quarkiverse.aitelemetry/quarkus-ai-telemetry-langfuse)

# Langfuse

The [Langfuse](https://langfuse.com) provider of [Quarkus AI Telemetry](../../README.md). This extension provides a type-safe REST client generated from the Langfuse OpenAPI specification, Dev Services for zero-config local development, and a Dev UI card for quick access to the Langfuse dashboard.

[Langfuse](https://langfuse.com) helps you ship AI Agents and Products from prototype to production and beyond. It provides observability (traces, sessions, scores), prompt management (versioning, deployment, A/B testing), and evaluation (datasets, experiments, LLM-as-a-judge) for LLM-powered applications.

## Features

- **Type-safe Langfuse API client** - Synchronous and asynchronous clients covering the full [Langfuse public API](https://langfuse.com/docs) (traces, prompts, scores, datasets, observations, skills, and more), built on the Quarkus REST Client Reactive.
- **Higher-level API operations** - Curated `LangfuseOperations` and `AsyncLangfuseOperations` (Mutiny) beans covering seventeen domains - models, datasets and dataset items, LLM connections, score configs, evaluation rules, evaluators and their versions, prompts, annotation queues and their items, comments, scores, observations, experiments and experiment items, and blob storage integrations. They offer find-by-id and find-by-name, existence checks, filtered views, lazy pagination with short-circuiting, idempotent resource initialization, and batch deletes that report an outcome per identifier, with an `api()` escape hatch to the raw client.
- **CDI integration** - Inject `LangfuseApi`, `LangfuseOperations`, or `AsyncLangfuseOperations` directly into your beans.
- **Dev Services** - Discovers or starts Langfuse by default in dev and test modes when you leave the base URL unset.
- **Dev UI** - Links to the dashboard of the discovered or newly started service.
- **Native image support** - Compatible with GraalVM native image compilation.
- **OpenTelemetry integration** - With OpenTelemetry tracing and the Langfuse integration enabled, the extension configures trace export to Langfuse.

## Modules

| Module | Purpose |
|--------|---------|
| [`client`](client/README.md) | Generated Langfuse API models and endpoint interfaces (embedded in the runtime JAR) |
| [`testcontainers`](testcontainers/README.md) | `LangfuseContainer` for Dev Services and tests (embedded in the deployment JAR) |
| [`runtime`](runtime/README.md) | The extension runtime, `quarkus-ai-telemetry-langfuse` |
| [`deployment`](deployment/README.md) | The extension build-time processor |

See [CONTEXT.md](CONTEXT.md) for the design context and the [integration tests](../../integration-tests/providers/langfuse/README.md).

## Compatibility

### Langfuse v4

This version of the extension requires **Langfuse v4**. If you are upgrading from a previous version of the extension that targeted Langfuse v3, complete the [Langfuse v4 migration](https://langfuse.com/changelog/2025-05-14-langfuse-v4) before upgrading the extension.

### Quarkus

The **0.10.0 and later** releases of the extension require **Quarkus 4.0 or later**. The 0.9.x line is the last to support Quarkus 3: applications on Quarkus 3.40 LTS should stay on the 0.9.x releases of the extension, and applications still on Quarkus 3.33 LTS should stay on the 0.8.x releases.

### Java

The **0.10.0 and later** releases of the extension require **Java 21 or later**, matching the Quarkus 4 baseline. Applications on Java 17 should stay on the 0.9.x releases of the extension.

### OpenAPI spec validation

The Langfuse v4 OpenAPI spec uses the `const` keyword (an OpenAPI 3.1 feature) while declaring version 3.0.1. The `openapi-generator-maven-plugin` cannot validate the spec with this incompatibility, so `skipValidateSpec` is set to `true` in the `quarkus-ai-telemetry-langfuse-client` module's POM (`providers/langfuse/client/pom.xml`). This does not affect code generation -- only the upfront validation check is bypassed. This is tracked upstream as [openapi-generator#10445](https://github.com/OpenAPITools/openapi-generator/issues/10445).

### Migrating Langfuse Applications

Releases up to 0.10.0 were published as `io.quarkiverse.langfuse:quarkus-langfuse`. Use `quarkus update` for this legacy dependency. If you already use AI Telemetry and reference the former Langfuse LangChain4j configuration classes, [migrate those references to core](../../migration/README.md#langchain4j-configuration-classes) and recompile. See [Migrating Langfuse Applications](https://docs.quarkiverse.io/quarkus-ai-telemetry/dev/langfuse/migrating-from-quarkus-langfuse.html) for OpenRewrite commands and manual steps.

The extension capability is now `io.quarkiverse.aitelemetry.langfuse`. The extension still provides the old `io.quarkiverse.langfuse` capability for compatibility, but it is deprecated and will be removed in a future release.

## Installation

Add the Langfuse extension to your project. It brings in [core](../../core/README.md) transitively.

OpenTelemetry is optional so you can use the Langfuse clients, manage prompts and datasets, or record scores without installing an application-wide tracing SDK. Dev Services and Dev UI also work without it.

**For full tracing support, add `io.quarkus:quarkus-opentelemetry` alongside the Langfuse extension.** Both [export targets](#export-target) require it. Quarkus LangChain4j is optional for export and provides [automatic chat and tool capture](#quarkus-langchain4j-integration) when present.

### Maven

```xml
<dependency>
    <groupId>io.quarkiverse.aitelemetry</groupId>
    <artifactId>quarkus-ai-telemetry-langfuse</artifactId>
    <version>${quarkus-ai-telemetry.version}</version>
</dependency>

<!-- Required for trace export -->
<dependency>
    <groupId>io.quarkus</groupId>
    <artifactId>quarkus-opentelemetry</artifactId>
</dependency>
```

### Gradle

Set `quarkusAiTelemetryVersion` in `gradle.properties` to the AI Telemetry version you want to use.

```groovy
implementation "io.quarkiverse.aitelemetry:quarkus-ai-telemetry-langfuse:${quarkusAiTelemetryVersion}"

// Required for trace export
implementation 'io.quarkus:quarkus-opentelemetry'
```

## Configuration

For an external instance or production, set all three connection properties in `application.properties`.

```properties
quarkus.ai-telemetry.langfuse.base-url=https://cloud.langfuse.com
quarkus.ai-telemetry.langfuse.public-key=pk-lf-...
quarkus.ai-telemetry.langfuse.secret-key=sk-lf-...
```

> To use [Dev Services](#dev-services) in dev and test modes, omit these settings or scope them to `%prod`. A base URL set for the active profile skips automatic discovery and startup.

### Configuration Reference

| Property | Type | Default | Description |
|---|---|---|---|
| `quarkus.ai-telemetry.langfuse.base-url` | `String` | _required_ | Base URL of the Langfuse server |
| `quarkus.ai-telemetry.langfuse.public-key` | `String` | _required_ | Langfuse project public key |
| `quarkus.ai-telemetry.langfuse.secret-key` | `String` | _required_ | Langfuse project secret key |
| `quarkus.ai-telemetry.langfuse.timeout` | `Duration` | `1m` | Default timeout for Langfuse API calls |
| `quarkus.ai-telemetry.langfuse.connect-timeout` | `Duration` | `${quarkus.ai-telemetry.langfuse.timeout}` | Timeout to establish a connection |
| `quarkus.ai-telemetry.langfuse.read-timeout` | `Duration` | `${quarkus.ai-telemetry.langfuse.timeout}` | Timeout for receiving a response |
| `quarkus.ai-telemetry.langfuse.log-requests` | `boolean` | `false` | Log outgoing requests |
| `quarkus.ai-telemetry.langfuse.log-responses` | `boolean` | `false` | Log incoming responses |
| `quarkus.ai-telemetry.langfuse.pretty-print` | `boolean` | `false` | Pretty-print JSON bodies in logs |
| `quarkus.ai-telemetry.langfuse.environment` | `String` | `default` | Environment added to each span before filtering when `export-target=ADDITIONAL_EXPORTER` |
| `quarkus.ai-telemetry.langfuse.otel.enabled` | `boolean` | `${quarkus.ai-telemetry.otel.enabled}` | Enable Langfuse trace export and request LangChain4j capture defaults when OpenTelemetry tracing is enabled at build time |
| `quarkus.ai-telemetry.langfuse.otel.export-target` | `ExportTarget` | `${quarkus.ai-telemetry.otel.export-target}` | Build-time target, either `ADDITIONAL_EXPORTER` or `DEFAULT_EXPORTER` |
| `quarkus.ai-telemetry.langfuse.otel.trace-ingestion-url` | `String` | `<base-url>/api/public/otel/v1/traces` | Derived URL exposed to callers. Configure the base URL and path to change delivery |
| `quarkus.ai-telemetry.langfuse.otel.trace-ingestion-path` | `String` | `api/public/otel/v1/traces` | Path relative to the base URL for the additional exporter |
| `quarkus.ai-telemetry.langfuse.otel.span-filter` | `SpanFilterType` | `${quarkus.ai-telemetry.otel.span-filter}` | With `export-target=ADDITIONAL_EXPORTER`, keep [AI spans and their ancestors](#ai-span-filtering) or set `ALL` to keep every enriched span |
| `quarkus.ai-telemetry.langfuse.otel.tls-configuration-name` | `String` | `${quarkus.otel.exporter.otlp.traces.tls-configuration-name:}` | Named TLS configuration (`quarkus.tls.<name>.*`) for HTTPS export (applies when `export-target=ADDITIONAL_EXPORTER`) |
| `quarkus.ai-telemetry.langfuse.otel.proxy-options.enabled` | `boolean` | `false` | Enable/disable proxy for OTel export (applies when `export-target=ADDITIONAL_EXPORTER`) |
| `quarkus.ai-telemetry.langfuse.otel.proxy-options.host` | `String` | _none_ | Proxy host (falls back to `https.proxyHost`/`http.proxyHost` JDK system properties) |
| `quarkus.ai-telemetry.langfuse.otel.proxy-options.port` | `int` | `3128` | Proxy port (falls back to `https.proxyPort`/`http.proxyPort` JDK system properties) |
| `quarkus.ai-telemetry.langfuse.otel.proxy-options.username` | `String` | _none_ | Proxy username (falls back to `https.proxyUser`/`http.proxyUser` JDK system properties) |
| `quarkus.ai-telemetry.langfuse.otel.proxy-options.password` | `String` | _none_ | Proxy password (falls back to `https.proxyPassword`/`http.proxyPassword` JDK system properties) |

## Usage

Simply inject `LangfuseApi` into your CDI beans. The extension automatically configures and provides the implementation:

```java
import io.quarkiverse.aitelemetry.langfuse.api.LangfuseApi;

@ApplicationScoped
public class MyService {

    @Inject
    LangfuseApi langfuseApi;

    public void listObservations() {
        // Synchronous call
        var observations = langfuseApi.observations().observationsGetMany(/* parameters */);

        // Asynchronous call
        var asyncObservations = langfuseApi.asyncObservations().observationsGetMany(/* parameters */);
    }

    public void listPrompts() {
        var prompts = langfuseApi.prompts().promptsList(/* parameters */);
    }

    public void listScores() {
        var scores = langfuseApi.scores().scoresGetMany(/* parameters */);
    }

    public void checkHealth() {
        var health = langfuseApi.health().healthHealth();
    }
}
```

### Available API Groups

The `LangfuseApi` bean provides access to the full [Langfuse public API](https://langfuse.com/docs). Each API group is available as a method, with both synchronous and asynchronous variants (e.g., `trace()` / `asyncTrace()`):

| API Group | Description |
|---|---|
| `health()` | Health check endpoints |
| `opentelemetry()` | OpenTelemetry trace ingestion (recommended for v4) |
| `observations()` | Query observations with selective fields and cursor pagination (v2) |
| `scores()` | Create scores (batch, `POST /api/public/scores`), query scores with cursor pagination (v3), and delete scores |
| `experiments()` | List experiments and experiment items (dataset runs) |
| `prompts()` | Manage, version, and retrieve prompts |
| `promptVersion()` | Manage individual prompt versions |
| `scoreConfigs()` | Manage score configurations |
| `datasets()` | Create and manage datasets |
| `datasetItems()` | Manage dataset items |
| `models()` | Create, upsert, and manage model definitions and pricing |
| `evaluators()` | Create and manage evaluators (v2) |
| `evaluationRules()` | Create and manage evaluation rules (v2) |
| `projects()` | Manage projects and API keys |
| `organizationModels()` | Manage organization model definitions (requires an organization-scoped API key and the `admin-api` entitlement) |
| `organizations()` | Manage organization memberships |
| `comments()` | Manage comments on traces |
| `media()` | Upload and manage media attachments |
| `metrics()` | Query usage metrics (v2) |
| `annotationQueues()` | Manage annotation queues for human review |
| `llmConnections()` | Manage LLM provider connections (project scope) |
| `blobStorageIntegrations()` | Manage blob storage integrations |
| `scim()` | SCIM user provisioning |
| `feedback()` | Submit feedback about Langfuse features |
| `unstableBillableUnits()` | Query billable units by project and time bucket (unstable, requires an organization-scoped API key and the `admin-api` entitlement) |
| `unstableDashboardWidgets()` | Create, get, list, update, and delete dashboard widgets (unstable) |
| `unstableDashboards()` | Create, list, update, and delete dashboards with placements (unstable) |
| `unstableTopics()` | Read topics, facets, maps, assignments, and summaries (unstable) |
| `skills()` | Manage skills, their versions, labels and file contents |
| `trace()` | Trace delete endpoints (reads are unavailable in v4 events_only mode; use `observations()`) |

Langfuse 4.94.0 returns an `UnstableDashboardWidgetRead` for a widget GET and for each item in a widget LIST. Use `getActualInstance()` to distinguish an `UnstableDashboardWidget` from an `UnstableInvalidDashboardWidget` when reading saved widgets.

## OpenTelemetry Integration

Langfuse configures trace export when your application includes `quarkus-opentelemetry` and both OpenTelemetry tracing and the Langfuse integration are enabled at build time. It uses your existing `quarkus.ai-telemetry.langfuse.public-key` and `quarkus.ai-telemetry.langfuse.secret-key` for authentication. Quarkus LangChain4j is optional.

### Trace Sampling

Quarkus 4 samples **10% of traces by default**. Sampling happens before any exporter runs, so an application that does not configure a sampler sends only a tenth of its LLM traces to Langfuse. To capture every trace:

```properties
quarkus.otel.traces.sampler=always_on
```

This is a standard Quarkus OpenTelemetry setting and applies to all exporters, not just Langfuse. If you keep the default ratio-based sampler, expect the traces in Langfuse to be a sample rather than a complete record.

### Export Target

The build-time property `quarkus.ai-telemetry.langfuse.otel.export-target` controls how spans reach Langfuse.
It inherits `quarkus.ai-telemetry.otel.export-target`, which defaults to `ADDITIONAL_EXPORTER`. An explicit Langfuse setting takes precedence.

- **`ADDITIONAL_EXPORTER`** (default) adds a dedicated Langfuse span processor alongside your other exporters. It enriches each span before applying `span-filter` to the Langfuse copy. These export steps leave other exporters unaffected. See [AI Span Filtering](#ai-span-filtering).
- **`DEFAULT_EXPORTER`** directs the standard Quarkus OTLP exporter to Langfuse, as in the [manual Quarkus LangChain4j configuration](https://docs.quarkiverse.io/quarkus-langchain4j/dev/observability.html#_manual_configuration_without_quarkus_langfuse). It sends all sampled spans without the dedicated processor's enrichment or filtering. The `span-filter` setting has no effect.

```properties
quarkus.ai-telemetry.langfuse.otel.export-target=DEFAULT_EXPORTER
```

For `DEFAULT_EXPORTER`, core supplies three defaults at configuration ordinal 50 when the base URL and both keys are present.
The endpoint is the base URL plus `/api/public/otel`, the headers carry Basic authentication using the UTF-8 project keys, and the traces protocol is `http/protobuf`.
Applications can override `quarkus.otel.exporter.otlp.endpoint`, `quarkus.otel.exporter.otlp.headers` and `quarkus.otel.exporter.otlp.traces.protocol` independently.
Only one active provider can select this target.

**Warning** Overriding the endpoint alone retains Langfuse authorization. Replace the headers too before directing the exporter to a different service.

For `ADDITIONAL_EXPORTER`, core joins `quarkus.ai-telemetry.langfuse.base-url` and `quarkus.ai-telemetry.langfuse.otel.trace-ingestion-path` with one slash.
The default path is `api/public/otel/v1/traces`. A deployment prefix on the base URL is preserved.
The exporter sends the project credentials and `x-langfuse-ingestion-version: 4` to this destination.
The `trace-ingestion-url` setting remains available to configuration callers. It does not select the HTTP destination or TLS settings.

Both targets support conversation ID propagation. By default, core copies `gen_ai.conversation.id` from parent baggage when a span starts without an ID.
Every exporter receiving the span can see this attribute. Set `quarkus.ai-telemetry.otel.propagate-conversation-id=false` at build time to disable copying while keeping explicit IDs.

### HTTPS / TLS

When `quarkus.ai-telemetry.langfuse.base-url` uses `https://` and `export-target=ADDITIONAL_EXPORTER` (the default), the dedicated Langfuse OTel exporter automatically connects over TLS with ALPN enabled.

By default, the exporter uses the Quarkus TLS registry and honors the TLS configuration specified in `quarkus.ai-telemetry.langfuse.otel.tls-configuration-name`. This setting defaults to `${quarkus.otel.exporter.otlp.traces.tls-configuration-name:}` (the OTel traces exporter's TLS configuration), falling back to the default `quarkus.tls.*` configuration if neither is explicitly set.

A missing named configuration fails startup for HTTPS. Plain HTTP skips the TLS registry.

For example, to configure a custom CA certificate or mTLS for the Langfuse exporter:

```properties
quarkus.ai-telemetry.langfuse.base-url=https://langfuse.internal.corp
quarkus.ai-telemetry.langfuse.otel.tls-configuration-name=langfuse-tls

quarkus.tls.langfuse-tls.trust-store.pem.certs=/path/to/langfuse-ca.crt
```

> **Note:** When using `export-target=DEFAULT_EXPORTER`, the standard Quarkus OpenTelemetry exporter is used instead, and TLS is configured using the standard `quarkus.otel.exporter.otlp.*` TLS configuration properties.

### Proxy Support

When `export-target=ADDITIONAL_EXPORTER`, the dedicated Langfuse exporter can connect through an HTTP/HTTPS proxy via `quarkus.ai-telemetry.langfuse.otel.proxy-options.*`:

```properties
quarkus.ai-telemetry.langfuse.otel.proxy-options.enabled=true
quarkus.ai-telemetry.langfuse.otel.proxy-options.host=proxy.internal.corp
quarkus.ai-telemetry.langfuse.otel.proxy-options.port=8080
```

An explicit proxy host takes precedence over JDK settings, including credentials. Without a configured port, Vert.x uses its default.
If `proxy-options.enabled=true` and `host` is omitted, the exporter automatically falls back to the standard JDK system properties (`https.proxyHost`/`https.proxyPort` for HTTPS, or `http.proxyHost`/`http.proxyPort` for HTTP).

### Export Failure Logging

The additional exporter reports each failed batch once under `io.quarkiverse.aitelemetry.core.otel.transport` after retries.
The warning includes the provider, submitted span count, destination without user info or query values, and the HTTP status code or root exception type when available.
Core omits headers, response text, exception messages and stack traces even at DEBUG. The SDK and HTTP sender can log separately.

### AI Span Filtering

With `export-target=ADDITIONAL_EXPORTER`, Langfuse inherits `quarkus.ai-telemetry.otel.span-filter` at runtime.
Set `quarkus.ai-telemetry.langfuse.otel.span-filter` to override it. If neither is set, the filter defaults to `AI_ONLY`.
With `AI_ONLY`, a span qualifies if it meets either rule.

- It has a `gen_ai.*` attribute other than `gen_ai.conversation.id`, such as `gen_ai.request.model`.
- It has any `langfuse.observation.*` attribute, such as `langfuse.observation.type=chain` or `langfuse.observation.level`.

The exporter follows each match's parent chain within the same trace and export batch. It stops at a missing parent and includes shared ancestors only once.
A propagated conversation ID or `langfuse.environment` alone does not qualify a span.
For example, suppose a batch contains an HTTP request span and two child spans, one for a chat and one for an unrelated database query. Langfuse receives the chat and its HTTP parent. The database span is excluded even if it carries the same conversation ID and environment.

To keep every sampled span and still apply Langfuse enrichment, set `span-filter=ALL`.

```properties
quarkus.ai-telemetry.langfuse.otel.span-filter=ALL
```

### Trace Enrichment

With `export-target=ADDITIONAL_EXPORTER`, the dedicated exporter adds `langfuse.environment` to every span before filtering, even with `span-filter=ALL`.
Set `quarkus.ai-telemetry.langfuse.environment` to override the value `default`.
The exporter maps [GenAI messages](https://opentelemetry.io/docs/specs/semconv/gen-ai/gen-ai-spans/) independently for each side.

- `langfuse.trace.input` uses `gen_ai.input.messages` and any structured `gen_ai.system_instructions`, falling back to `gen_ai.prompt`.
- `langfuse.trace.output` uses `gen_ai.output.messages`, falling back to `gen_ai.completion`.

For a structured message array, the exporter prepends separate instructions as a `system` message unless the array already contains one.
With instructions alone, input contains just that system message.
The exporter renders structured messages as JSON and copies strings verbatim, including whitespace.
It never parses JSON strings or merges them with structured instructions.
If an ended OpenTelemetry SDK span stores input as a string attribute and instructions as a structured value, only the system message appears in `langfuse.trace.input`.

Quarkus LangChain4j 2.0.0 writes the legacy `gen_ai.prompt` and `gen_ai.completion` attributes when the corresponding capture settings are enabled.

### Quarkus LangChain4j Integration

Both Langfuse export targets request shared defaults for [LangChain4j prompt tracing](https://docs.quarkiverse.io/quarkus-langchain4j/dev/observability.html#_configure_langchain4j_prompt_tracing). When Quarkus LangChain4j is available, core enables capture of prompts, completions, tool arguments and tool results by default.

These defaults are set at a low priority, so you can override any of them in `application.properties` or via environment variables.

**Every exporter receiving these spans can see the captured content.** Disabling Langfuse withdraws only its request. Another active provider can still request the same defaults.
Set `quarkus.ai-telemetry.langchain4j.tracing.defaults-enabled=false` at build time to skip automatic capture defaults while keeping export and explicit capture settings in effect. See the [capture settings and examples](https://docs.quarkiverse.io/quarkus-ai-telemetry/dev/langfuse/opentelemetry.html#langchain4j-capture).

### Zero-Config with Dev Services

When [Dev Services](#dev-services) discovers or starts Langfuse, it supplies the base URL and both project keys for either export target. If you set the base URL yourself, supply both keys as well.

### Disabling the Integration

Both export targets inherit `quarkus.ai-telemetry.otel.enabled`. An explicit `quarkus.ai-telemetry.langfuse.otel.enabled` overrides this preference in either direction.
To disable Langfuse trace export and withdraw its request for capture defaults, set the following build-time property.

```properties
quarkus.ai-telemetry.langfuse.otel.enabled=false
```

Langfuse also skips both registrations if `quarkus-opentelemetry` is absent, `quarkus.otel.enabled=false` or `quarkus.otel.traces.enabled=false`. The client and operations beans remain available.

Setting `quarkus.otel.sdk.disabled=true` at runtime stops SDK export without changing build-time registrations. With the default `ADDITIONAL_EXPORTER` target, the Langfuse span processor becomes a no-op.

## Dev Services

With a container runtime available, run `quarkus dev` without setting a Langfuse base URL. By default, Quarkus discovers a service or starts a stack in dev and test modes. Dev Services supplies the base URL and both project keys. It never runs in production.

### Startup and Sharing

Langfuse inherits `enabled` and `shared` independently at build time. Both default to `true`. To enable Langfuse when the AI Telemetry default is off, leave the base URL unset and keep Quarkus Dev Services enabled.

```properties
quarkus.ai-telemetry.devservices.enabled=false
quarkus.ai-telemetry.langfuse.devservices.enabled=true
```

Setting `quarkus.devservices.enabled=false` disables all Quarkus Dev Services, including Langfuse. If Langfuse needs a service but the container runtime is unavailable, core logs a warning and skips discovery and startup. The client still requires all three connection properties.

In dev mode, Quarkus first looks for a container with the configured service name (default `langfuse`) on either the `io.quarkus.devservice` or `quarkus-dev-service-langfuse` label. Test mode skips this lookup. To skip it for Langfuse in dev mode, override sharing separately.

```properties
quarkus.ai-telemetry.devservices.shared=true
quarkus.ai-telemetry.langfuse.devservices.shared=false
```

With `shared=false`, Quarkus may still label a new container for other applications to find. You can configure Compose independently. In dev and test modes, a skipped or unsuccessful label lookup falls back to Compose discovery using the web image and internal port.

Both lookups use the configured internal web port (default `3000`). A custom image must listen there. The API and dashboard URLs use the mapped host port.

### Connect to a Local Instance

An open port on `localhost:3000` has no effect on startup. To use Langfuse running there, set the environment variables to the project's API keys and add these settings to `application.properties`.

```properties
%dev.quarkus.ai-telemetry.langfuse.base-url=http://localhost:3000
%dev.quarkus.ai-telemetry.langfuse.public-key=${LANGFUSE_PUBLIC_KEY}
%dev.quarkus.ai-telemetry.langfuse.secret-key=${LANGFUSE_SECRET_KEY}
```

A nonempty base URL in the active profile skips discovery and startup, even if you explicitly enabled Langfuse Dev Services. Quarkus checks expressions such as `${LANGFUSE_URL}` before expansion. Project keys alone do not select an external connection.

### Live Reload

A URL supplied by Dev Services at runtime does not count as application configuration on reload. Quarkus can reuse the application's unchanged stack within a dev session even with `shared=false`.

If you set the URL yourself, supply both keys even if the URL matches the previous one. Quarkus stops a stack it started for this application and leaves a discovered service running. Remove the connection settings to restore automatic discovery and startup.

### Local Stack

If neither lookup finds a service, Testcontainers starts six components.

- **Langfuse server** - The main Langfuse application
- **PostgreSQL** - Primary database
- **ClickHouse** - Analytics database
- **Redis** - Cache
- **MinIO** - Object storage (for media/blob storage)
- **Worker** - Background job processing

A new stack initializes an organization, a user and a project with the keys `pk-lf-quarkus` and `sk-lf-quarkus`. When sharing a stack, make sure your keys match its project.

The Langfuse server and worker images are pinned to the Langfuse release whose OpenAPI specification the client is generated from, so the default server always serves the API the extension was built against. A weekly CI job moves both to newer Langfuse releases once the build passes against them. To run a different release, set `quarkus.ai-telemetry.langfuse.devservices.langfuse.image-version`. It applies to both the server and the worker, so they always stay on the same release. Set `image-name` on either one to use a custom image instead.

### Dev Services Configuration

| Property | Type | Default | Description |
|---|---|---|---|
| `quarkus.ai-telemetry.langfuse.devservices.enabled` | `boolean` | `${quarkus.ai-telemetry.devservices.enabled}` | Discover or start Langfuse in dev and test modes |
| `quarkus.ai-telemetry.langfuse.devservices.shared` | `boolean` | `${quarkus.ai-telemetry.devservices.shared}` | Look up labeled containers in dev mode |
| `quarkus.ai-telemetry.langfuse.devservices.service-name` | `String` | `langfuse` | Label value for container discovery in dev mode |
| `quarkus.ai-telemetry.langfuse.devservices.langfuse.image-version` | `String` | _(Langfuse release the client is generated from)_ | Langfuse release shared by the server and worker images |
| `quarkus.ai-telemetry.langfuse.devservices.langfuse.image-name` | `String` | _(official image at `image-version`)_ | Langfuse server container image |
| `quarkus.ai-telemetry.langfuse.devservices.langfuse.port` | `int` | `3000` | Internal web port used for discovery and host port mapping. The image must listen on this port. |
| `quarkus.ai-telemetry.langfuse.devservices.langfuse.public-key` | `String` | `pk-lf-quarkus` | Project public key. Langfuse 4.96.0 and later require the `pk-lf-` prefix. |
| `quarkus.ai-telemetry.langfuse.devservices.langfuse.secret-key` | `String` | `sk-lf-quarkus` | Project secret key. Langfuse 4.96.0 and later require the `sk-lf-` prefix. |
| `quarkus.ai-telemetry.langfuse.devservices.langfuse.startup-timeout` | `Duration` | `PT3M` | Container startup timeout |

The Langfuse server also has properties to configure the initial organization, project, and user. See the [full configuration reference](https://docs.quarkiverse.io/quarkus-ai-telemetry/dev/langfuse/all-config.html) for details.

## Dev UI

In local dev mode, open the **Langfuse** card in the Quarkus Dev UI to reach the dashboard of the service Quarkus discovered or started. For a new stack, the default login is `quarkus@quarkus.io` with password `quarkuslangfuse`.

## Documentation

The full documentation is available at [https://docs.quarkiverse.io/quarkus-ai-telemetry/dev/langfuse/index.html](https://docs.quarkiverse.io/quarkus-ai-telemetry/dev/langfuse/index.html). The project-wide documentation is at [https://docs.quarkiverse.io/quarkus-ai-telemetry/dev/index.html](https://docs.quarkiverse.io/quarkus-ai-telemetry/dev/index.html).

For the design context of this provider, see [CONTEXT.md](CONTEXT.md). Contributors are listed in the [root README](../../README.md#contributors-).
