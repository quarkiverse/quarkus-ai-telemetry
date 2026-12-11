package io.quarkiverse.aitelemetry.langfuse.it;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.concurrent.ExecutionException;

import jakarta.inject.Inject;

import org.junit.jupiter.api.Test;

import io.quarkiverse.aitelemetry.langfuse.api.LangfuseApi;
import io.quarkiverse.aitelemetry.langfuse.api.unstableTopics.UnstableTopicsApi.APIUnstableTopicsGetFacetRequest;
import io.quarkiverse.aitelemetry.langfuse.api.unstableTopics.UnstableTopicsApi.APIUnstableTopicsGetRequest;
import io.quarkiverse.aitelemetry.langfuse.api.unstableTopics.UnstableTopicsApi.APIUnstableTopicsGetRuleRequest;
import io.quarkiverse.aitelemetry.langfuse.api.unstableTopics.UnstableTopicsApi.APIUnstableTopicsListAssignmentsRequest;
import io.quarkiverse.aitelemetry.langfuse.api.unstableTopics.UnstableTopicsApi.APIUnstableTopicsListFacetsRequest;
import io.quarkiverse.aitelemetry.langfuse.api.unstableTopics.UnstableTopicsApi.APIUnstableTopicsListRequest;
import io.quarkiverse.aitelemetry.langfuse.api.unstableTopics.UnstableTopicsApi.APIUnstableTopicsListRulesRequest;
import io.quarkiverse.aitelemetry.langfuse.api.unstableTopics.UnstableTopicsApi.APIUnstableTopicsListSummariesRequest;
import io.quarkiverse.aitelemetry.langfuse.client.LangfuseNotFoundException;
import io.quarkus.test.junit.QuarkusTest;

@QuarkusTest
class UnstableTopicsApiAsyncTest {

    @Inject
    LangfuseApi client;

    @Test
    void listTopics() {
        var request = APIUnstableTopicsListRequest.newBuilder()
                .page(1)
                .limit(2)
                .build();

        assertThat(client.asyncUnstableTopics().unstableTopicsList(request))
                .succeedsWithin(Duration.ofSeconds(5))
                .satisfies(response -> {
                    assertThat(response.getData()).hasSizeLessThanOrEqualTo(2);
                    assertThat(response.getMeta().getPage()).isEqualTo(1);
                });
    }

    @Test
    void listFacets() {
        var request = APIUnstableTopicsListFacetsRequest.newBuilder()
                .page(1)
                .limit(2)
                .build();

        assertThat(client.asyncUnstableTopics().unstableTopicsListFacets(request))
                .succeedsWithin(Duration.ofSeconds(5))
                .satisfies(response -> {
                    assertThat(response.getData()).hasSizeLessThanOrEqualTo(2);
                    assertThat(response.getMeta().getPage()).isEqualTo(1);
                });
    }

    @Test
    void listRules() {
        var request = APIUnstableTopicsListRulesRequest.newBuilder()
                .page(1)
                .limit(2)
                .build();

        assertThat(client.asyncUnstableTopics().unstableTopicsListRules(request))
                .succeedsWithin(Duration.ofSeconds(5))
                .satisfies(response -> {
                    assertThat(response.getData()).hasSizeLessThanOrEqualTo(2);
                    assertThat(response.getMeta().getPage()).isEqualTo(1);
                });
    }

    @Test
    void listAssignments() {
        var request = APIUnstableTopicsListAssignmentsRequest.newBuilder()
                .limit(2)
                .build();

        assertThat(client.asyncUnstableTopics().unstableTopicsListAssignments(request))
                .succeedsWithin(Duration.ofSeconds(5))
                .satisfies(response -> {
                    assertThat(response.getData()).hasSizeLessThanOrEqualTo(2);
                    assertThat(response.getWindow()).isNotNull();
                });
    }

    @Test
    void listSummaries() {
        var request = APIUnstableTopicsListSummariesRequest.newBuilder()
                .limit(2)
                .build();

        assertThat(client.asyncUnstableTopics().unstableTopicsListSummaries(request))
                .succeedsWithin(Duration.ofSeconds(5))
                .satisfies(response -> {
                    assertThat(response.getData()).hasSizeLessThanOrEqualTo(2);
                    assertThat(response.getWindow()).isNotNull();
                });
    }

    @Test
    void getUnknownTopic() {
        var request = APIUnstableTopicsGetRequest.newBuilder()
                .topicStableId("missing-topic")
                .build();

        assertThat(client.asyncUnstableTopics().unstableTopicsGet(request))
                .failsWithin(Duration.ofSeconds(5))
                .withThrowableOfType(ExecutionException.class)
                .withCauseInstanceOf(LangfuseNotFoundException.class);
    }

    @Test
    void getUnknownFacet() {
        var request = APIUnstableTopicsGetFacetRequest.newBuilder()
                .facetId("missing-facet")
                .build();

        assertThat(client.asyncUnstableTopics().unstableTopicsGetFacet(request))
                .failsWithin(Duration.ofSeconds(5))
                .withThrowableOfType(ExecutionException.class)
                .withCauseInstanceOf(LangfuseNotFoundException.class);
    }

    @Test
    void getUnknownRule() {
        var request = APIUnstableTopicsGetRuleRequest.newBuilder()
                .ruleId("missing-rule")
                .build();

        assertThat(client.asyncUnstableTopics().unstableTopicsGetRule(request))
                .failsWithin(Duration.ofSeconds(5))
                .withThrowableOfType(ExecutionException.class)
                .withCauseInstanceOf(LangfuseNotFoundException.class);
    }
}
