# Langfuse OTel Without LangChain4j Integration Tests

`quarkus-ai-telemetry-integration-tests-langfuse-otel-no-lc4j` is a Quarkus application with `quarkus-opentelemetry` on the classpath and `quarkus-langchain4j` absent.

Part of the [Langfuse integration tests](../README.md).

## Why it exists

With OpenTelemetry tracing and the Langfuse integration enabled, Langfuse can export spans without Quarkus LangChain4j. This module verifies that export works and core skips the LangChain4j capture defaults.

## What it contains

- `OtelExportResource`, a small REST endpoint that produces spans
- `LangfuseOtelBeansTest`, which asserts the SDK discovers an additional processor and the Langfuse client and API beans exist and that both the shared capture source and the LangChain4j tracing properties are absent
- `LangfuseOtelExportIT`, which asserts spans are exported to a stubbed Langfuse
- Dev Services disabled, with a fixed `base-url` and keys, so no containers are needed

## Build

```shell
./mvnw -pl integration-tests/providers/langfuse/otel-no-lc4j -am verify
./mvnw -pl integration-tests/providers/langfuse/otel-no-lc4j -am verify -Pnative
```

The `native` profile runs `LangfuseOtelExportIT`. To run it against the packaged JVM application, add `-DskipITs=false` to the first command.
