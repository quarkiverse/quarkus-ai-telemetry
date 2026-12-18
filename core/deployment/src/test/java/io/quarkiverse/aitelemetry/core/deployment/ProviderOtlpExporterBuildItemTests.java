package io.quarkiverse.aitelemetry.core.deployment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.jboss.jandex.DotName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import io.quarkiverse.aitelemetry.core.deployment.config.AiTelemetryBuildTimeConfig;
import io.quarkiverse.aitelemetry.core.otel.DefaultOtlpConfigBuilder;
import io.quarkiverse.aitelemetry.core.otel.OtlpDestinationProvider;
import io.quarkus.runtime.configuration.ConfigurationException;

class ProviderOtlpExporterBuildItemTests {
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = " ")
    void requiresAProviderName(String name) {
        assertThatThrownBy(() -> defaultExporter(name))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("providerName");
    }

    @Test
    void requiresThePreferenceAndTheRouteSpecificClass() {
        var defaults = ProviderOtlpExporterBuildItem.defaultExporter()
                .providerName("example")
                .configBuilder(DefaultOtlpConfigBuilder.class);
        assertThatThrownBy(defaults::build)
                .hasMessageContaining("enabled");
        assertThatThrownBy(() -> ProviderOtlpExporterBuildItem.defaultExporter()
                .enabled(true)
                .providerName("example")
                .build())
                .hasMessageContaining("configBuilder");
        assertThatThrownBy(() -> ProviderOtlpExporterBuildItem.additionalExporter()
                .enabled(false)
                .providerName("example")
                .build())
                .hasMessageContaining("destinationProvider");
    }

    @Test
    void snapshotsInputsAndDefaultsCaptureToFalse() {
        var input = DotName.createSimple("example.Settings");
        var builder = ProviderOtlpExporterBuildItem.additionalExporter()
                .providerName("example")
                .enabled(false)
                .destinationProvider(OtlpDestinationProvider.class)
                .addInjectionPoint(input);
        var item = builder.build();
        builder.addInjectionPoint(DotName.createSimple("example.Other"))
                .requestLangChain4jTracingDefaults(true)
                .enabled(true);
        assertThat(item)
                .returns(false, ProviderOtlpExporterBuildItem::requestsLangChain4jTracingDefaults)
                .returns(false, ProviderOtlpExporterBuildItem::isEnabled);
        var route = (ProviderOtlpExporterBuildItem.AdditionalExporter) item.route();
        assertThat(route.injectionPoints())
                .containsExactly(input)
                .isUnmodifiable();
    }

    @Test
    void rejectsCompetingDefaultsBeforeProducingAnyRegistration() {
        var items = List.of(defaultExporter("west"), defaultExporter("east"));
        var processor = new OtlpExporterProcessor();
        var config = ExampleProvider.createBuildTimeMappings(Map.of())
                .getConfigMapping(AiTelemetryBuildTimeConfig.class);
        var registrations = new ArrayList<Object>();
        assertThatThrownBy(() -> processor.registerExporters(items, Optional.of(new OpenTelemetryAvailableBuildItem(true)),
                config, registrations::add, registrations::add, registrations::add))
                .isInstanceOf(ConfigurationException.class)
                .hasMessageContainingAll("east", "west", "DEFAULT_EXPORTER", "ADDITIONAL_EXPORTER");
        assertThat(registrations)
                .isEmpty();
    }

    private static ProviderOtlpExporterBuildItem defaultExporter(String name) {
        return ProviderOtlpExporterBuildItem.defaultExporter()
                .enabled(true)
                .providerName(name)
                .configBuilder(DefaultOtlpConfigBuilder.class)
                .build();
    }
}
