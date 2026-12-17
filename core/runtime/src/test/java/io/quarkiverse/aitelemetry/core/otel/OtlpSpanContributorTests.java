package io.quarkiverse.aitelemetry.core.otel;

import static io.quarkiverse.aitelemetry.core.otel.OtlpDestinationTests.exampleDestinationBuilder;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.api.common.AttributesBuilder;
import io.opentelemetry.sdk.trace.data.SpanData;

class OtlpSpanContributorTests {
    private static final AttributeKey<String> MARKER = AttributeKey.stringKey("example.marker");

    @Test
    void keepsCallbacksLocalToTheDestinationThatRegistersThem() {
        var minimal = exampleDestinationBuilder()
                .build();
        var customized = exampleDestinationBuilder()
                .addSpanContributor(new ObservationContributor("custom"))
                .build();
        var copy = customized.toBuilder()
                .build();

        assertThat(minimal.headers())
                .isEmpty();
        assertThat(minimal.contributors())
                .isEmpty();
        assertThat(copy.contributors())
                .containsExactlyElementsOf(customized.contributors())
                .singleElement()
                .satisfies(contributor -> {
                    var attributes = Attributes.builder();
                    var span = mock(SpanData.class);
                    when(span.getName()).thenReturn("observation");

                    contributor.contribute(span, attributes);

                    assertThat(attributes.build())
                            .isEqualTo(Attributes.of(MARKER, "custom"));
                    assertThat(contributor.matchesAdditionalSpan(span))
                            .isTrue();
                });
    }

    @Test
    void addsNoAttributesOrMatchesByDefault() {
        var contributor = new OtlpSpanContributor() {
        };
        var span = mock(SpanData.class);
        var attributes = Attributes.builder();

        contributor.contribute(span, attributes);

        assertThat(attributes.build())
                .isEqualTo(Attributes.empty());
        assertThat(contributor.matchesAdditionalSpan(span))
                .isFalse();
    }

    @Test
    void allowsEnrichmentWithoutMatchingOrDeclaringKeys() {
        var contributor = new Marker("enriched");
        var attributes = Attributes.builder();
        var span = mock(SpanData.class);

        contributor.contribute(span, attributes);

        assertThat(attributes.build())
                .isEqualTo(Attributes.of(MARKER, "enriched"));
        assertThat(contributor.matchesAdditionalSpan(span))
                .isFalse();
        assertThat(contributor.declaredAttributeKeys())
                .isEmpty();
    }

    @Test
    void allowsMatchingWithoutAddingAttributes() {
        var contributor = new OtlpSpanContributor() {
            @Override
            public boolean matchesAdditionalSpan(SpanData span) {
                return "observation".equals(span.getName());
            }
        };
        var span = mock(SpanData.class);
        when(span.getName()).thenReturn("observation");
        var attributes = Attributes.builder();

        contributor.contribute(span, attributes);

        assertThat(attributes.build())
                .isEqualTo(Attributes.empty());
        assertThat(contributor.matchesAdditionalSpan(span))
                .isTrue();
    }

    @Test
    void appendsSingleConcreteListMixedListAndArrayRegistrationsInOrder() {
        var first = new Marker("one");
        var concrete = new ArrayList<>(List.of(new Marker("two"), new Marker("three")));
        var array = new Marker[] { new Marker("four"), new Marker("five") };
        var observation = new ObservationContributor("six");
        List<OtlpSpanContributor> mixed = List.of(observation, new Marker("seven"));
        var builder = exampleDestinationBuilder()
                .addSpanContributor(first)
                .addSpanContributors(concrete)
                .addSpanContributors(array)
                .addSpanContributors(List.of())
                .addSpanContributors()
                .addSpanContributors(mixed);
        concrete.clear();
        array[0] = new Marker("changed");
        var original = builder.build();
        builder.addSpanContributor(new Marker("later"));
        var copy = original.toBuilder()
                .addSpanContributors(new Marker("eight"), new Marker("nine"))
                .build();

        assertThat(original.contributors())
                .containsExactly(first, new Marker("two"), new Marker("three"), new Marker("four"),
                        new Marker("five"), observation, new Marker("seven"));
        assertThat(copy.contributors())
                .hasSize(9)
                .startsWith(original.contributors().toArray(OtlpSpanContributor[]::new))
                .endsWith(new Marker("eight"), new Marker("nine"));
        assertThatThrownBy(() -> original.contributors().clear())
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> copy.contributors().clear())
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void rejectsDuplicateDeclarationsAcrossRegistrationMethodsWithoutIncludingValues() {
        var builder = exampleDestinationBuilder()
                .addSpanContributor(new Marker("dynamic"))
                .addSpanContributors(List.of(new ObservationContributor("private-value")))
                .addSpanContributors(new DeclaredKey(MARKER), new Marker("other"));

        assertThatThrownBy(builder::build)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Attribute '%s' declared by both %s and %s", MARKER.getKey(),
                        ObservationContributor.class.getName(), DeclaredKey.class.getName());
    }

    @Test
    void rejectsMatchingNamesAcrossValueTypesOnlyOnTheSameDestination() {
        var first = exampleDestinationBuilder()
                .addSpanContributor(new ObservationContributor("first"))
                .build();
        var second = exampleDestinationBuilder()
                .addSpanContributor(new DeclaredKey(AttributeKey.longKey(MARKER.getKey())))
                .build();
        var combined = first.toBuilder()
                .addSpanContributors(second.contributors());

        assertThatThrownBy(combined::build)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(MARKER.getKey());
        assertThat(first.contributors())
                .containsExactly(new ObservationContributor("first"));
    }

    @Test
    void keepsSafeDiagnosticContextSeparateFromTheCause() {
        var key = AttributeKey.longKey("example.tokens");
        var cause = new NumberFormatException("sensitive payload");
        var keyed = new SpanContributionException(key, "Invalid token count", cause);
        var unkeyed = new SpanContributionException("Invalid observation", cause);

        assertThat(keyed.attribute())
                .contains(key);
        assertThat(unkeyed.attribute())
                .isEmpty();
        assertThat(keyed.safeReason())
                .isEqualTo("Invalid token count");
        assertThat(unkeyed.safeReason())
                .isEqualTo("Invalid observation");
        assertThat(List.of(keyed, unkeyed))
                .allSatisfy(failure -> {
                    assertThat(failure.getCause())
                            .isSameAs(cause);
                    assertThat(failure.toString())
                            .doesNotContain("sensitive payload");
                });
    }

    private record Marker(String value) implements OtlpSpanContributor {
        @Override
        public void contribute(SpanData span, AttributesBuilder attributes) {
            attributes.put(MARKER, value);
        }
    }

    private record ObservationContributor(String value) implements OtlpSpanContributor {
        @Override
        public Set<AttributeKey<?>> declaredAttributeKeys() {
            return Set.of(MARKER, AttributeKey.booleanKey("example.flag"));
        }

        @Override
        public void contribute(SpanData span, AttributesBuilder attributes) {
            attributes.put(MARKER, value);
        }

        @Override
        public boolean matchesAdditionalSpan(SpanData span) {
            return "observation".equals(span.getName());
        }
    }

    private record DeclaredKey(AttributeKey<?> key) implements OtlpSpanContributor {
        @Override
        public Set<AttributeKey<?>> declaredAttributeKeys() {
            return Set.of(key);
        }
    }
}
