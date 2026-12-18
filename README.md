[![Version](https://img.shields.io/maven-central/v/io.quarkiverse.aitelemetry/quarkus-ai-telemetry-bom?logo=apache-maven&style=flat-square)](https://central.sonatype.com/artifact/io.quarkiverse.aitelemetry/quarkus-ai-telemetry-bom)

<!-- ALL-CONTRIBUTORS-BADGE:START - Do not remove or modify this section -->
[![All Contributors](https://img.shields.io/badge/all_contributors-3-orange.svg?style=flat-square)](#contributors-)
<!-- ALL-CONTRIBUTORS-BADGE:END -->

# Quarkus AI Telemetry

Quarkus extensions for AI observability, tracing and evaluation. Each observability platform is a *provider*: one extension, one set of configuration properties and one documentation section per platform.

## Providers

| Provider                        | Status    | Artifact                                                  | Documentation                                                                                                                              |
|---------------------------------|-----------|-----------------------------------------------------------|--------------------------------------------------------------------------------------------------------------------------------------------|
| [Langfuse](providers/langfuse/README.md) | Available | `io.quarkiverse.aitelemetry:quarkus-ai-telemetry-langfuse` | [Docs](https://docs.quarkiverse.io/quarkus-ai-telemetry/dev/langfuse/index.html) |
| [LangSmith](https://www.langchain.com/langsmith) | Planned | Not available yet | Not available yet |
| [Arize](https://arize.com)      | Planned   | Not available yet                                         | Not available yet                                                                                                                          |

## Shared Concepts

- **OpenTelemetry export** - With OpenTelemetry tracing enabled, a provider can export AI spans that follow the [OpenTelemetry GenAI semantic conventions](https://opentelemetry.io/docs/specs/semconv/gen-ai/gen-ai-spans/).
- **Quarkus LangChain4j integration** - When Quarkus LangChain4j is available, core supplies [application-wide capture defaults](providers/langfuse/README.md#quarkus-langchain4j-integration) at the request of tracing providers. Prompts, completions, tool arguments and tool results may be visible to every exporter receiving those spans.
- **Dev Services** - In dev and test modes, a provider can discover or start a local service and supply the connection settings.
- **Dev UI** - A provider can contribute a Dev UI card linking to its platform's dashboard.
- **Configuration** - Providers can inherit [shared defaults](https://docs.quarkiverse.io/quarkus-ai-telemetry/dev/all-config.html) under `quarkus.ai-telemetry.*` and override them under `quarkus.ai-telemetry.<provider>.*`. [Langfuse](providers/langfuse/README.md) inherits trace enablement, export target and runtime span filter defaults.

## Installation

Import the `quarkus-ai-telemetry-bom` to manage the versions of every provider artifact, then add the extension of the provider you want. See the provider's README for the exact dependency and its configuration, for example [Langfuse](providers/langfuse/README.md#installation).

Your provider brings in [core](core/README.md) transitively. OpenTelemetry is optional so applications can use provider APIs without installing an application-wide tracing SDK.

**For full tracing support, add `io.quarkus:quarkus-opentelemetry` to your application.** Providers need it to export spans. Quarkus LangChain4j is optional for export. See the [Langfuse installation examples](providers/langfuse/README.md#installation).

```xml
<dependencyManagement>
    <dependencies>
        <dependency>
            <groupId>io.quarkiverse.aitelemetry</groupId>
            <artifactId>quarkus-ai-telemetry-bom</artifactId>
            <version>${quarkus-ai-telemetry.version}</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
    </dependencies>
</dependencyManagement>
```

## Migrating Langfuse Applications

Run `quarkus update` to migrate from `quarkus-langfuse` 0.10.0 or earlier. If you already use AI Telemetry and reference the former Langfuse LangChain4j configuration classes, [run the OpenRewrite recipe directly](migration/README.md#usage) or [migrate by hand](https://docs.quarkiverse.io/quarkus-ai-telemetry/dev/langfuse/migrating-from-quarkus-langfuse.html#langchain4j-types) and recompile.

## Module Layout

The [shared extension](core/README.md) detects optional integrations at build time. [Providers](providers/README.md) contribute export targets and request capture defaults. Core registers eligible exporters and handles batching, filtering and delivery for additional destinations. At runtime, providers can use core to resolve GenAI messages and select AI spans with their ancestors from each export batch.

```text
core/
├── runtime                # Extension metadata, span filter default, GenAI message handling and AI span filtering
└── deployment             # Build-time defaults and optional integration detection
providers/<provider>/
├── runtime                # Provider code and configuration
└── deployment             # Provider build steps
```

## Documentation

- [Reference documentation](https://docs.quarkiverse.io/quarkus-ai-telemetry/dev/index.html)
- [Adding a Provider](https://docs.quarkiverse.io/quarkus-ai-telemetry/dev/adding-a-provider.html) for core dependencies, build steps, message rendering and span selection
- [CONTEXT.md](CONTEXT.md#module-layout) for the full module layout and design context

## Contributors ✨

Thanks goes to these wonderful people ([emoji key](https://allcontributors.org/docs/en/emoji-key)):

<!-- ALL-CONTRIBUTORS-LIST:START - Do not remove or modify this section -->
<!-- prettier-ignore-start -->
<!-- markdownlint-disable -->
<table>
  <tbody>
    <tr>
      <td align="center" valign="top" width="14.28%"><a href="https://developers.redhat.com/author/eric-deandrea"><img src="https://avatars.githubusercontent.com/u/363447?v=4?s=100" width="100px;" alt="Eric Deandrea"/><br /><sub><b>Eric Deandrea</b></sub></a><br /><a href="https://github.com/quarkiverse/quarkus-ai-telemetry/commits?author=edeandrea" title="Code">💻</a> <a href="#maintenance-edeandrea" title="Maintenance">🚧</a> <a href="https://github.com/quarkiverse/quarkus-ai-telemetry/commits?author=edeandrea" title="Tests">⚠️</a> <a href="#ideas-edeandrea" title="Ideas, Planning, & Feedback">🤔</a> <a href="#content-edeandrea" title="Content">🖋</a> <a href="https://github.com/quarkiverse/quarkus-ai-telemetry/commits?author=edeandrea" title="Documentation">📖</a></td>
      <td align="center" valign="top" width="14.28%"><a href="http://bill.burkecentral.com"><img src="https://avatars.githubusercontent.com/u/704239?v=4?s=100" width="100px;" alt="Bill Burke"/><br /><sub><b>Bill Burke</b></sub></a><br /><a href="https://github.com/quarkiverse/quarkus-ai-telemetry/commits?author=patriot1burke" title="Code">💻</a> <a href="#maintenance-patriot1burke" title="Maintenance">🚧</a> <a href="#content-patriot1burke" title="Content">🖋</a> <a href="https://github.com/quarkiverse/quarkus-ai-telemetry/commits?author=patriot1burke" title="Documentation">📖</a> <a href="#ideas-patriot1burke" title="Ideas, Planning, & Feedback">🤔</a></td>
      <td align="center" valign="top" width="14.28%"><a href="http://blog.omatheusmesmo.dev"><img src="https://avatars.githubusercontent.com/u/99829531?v=4?s=100" width="100px;" alt="Matheus Oliveira"/><br /><sub><b>Matheus Oliveira</b></sub></a><br /><a href="https://github.com/quarkiverse/quarkus-ai-telemetry/commits?author=omatheusmesmo" title="Code">💻</a> <a href="#design-omatheusmesmo" title="Design">🎨</a> <a href="#maintenance-omatheusmesmo" title="Maintenance">🚧</a></td>
    </tr>
  </tbody>
</table>

<!-- markdownlint-restore -->
<!-- prettier-ignore-end -->

<!-- ALL-CONTRIBUTORS-LIST:END -->

This project follows the [all-contributors](https://github.com/all-contributors/all-contributors) specification. Contributions of any kind welcome!
