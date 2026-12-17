package io.quarkiverse.aitelemetry.core.config;

/**
 * Selects the trace exporter for a provider at build time.
 */
public enum ExportTarget {
    /**
     * Configure the application's built-in Quarkus OTLP exporter.
     */
    DEFAULT_EXPORTER,

    /**
     * Add a dedicated provider exporter alongside the application's exporters.
     */
    ADDITIONAL_EXPORTER
}
