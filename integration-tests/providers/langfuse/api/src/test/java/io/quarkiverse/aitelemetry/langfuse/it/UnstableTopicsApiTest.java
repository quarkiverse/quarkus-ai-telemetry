package io.quarkiverse.aitelemetry.langfuse.it;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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
class UnstableTopicsApiTest {

    @Inject
    LangfuseApi client;

    @Test
    void listTopics() {
        var request = APIUnstableTopicsListRequest.newBuilder()
                .page(1)
                .limit(2)
                .build();

        assertThat(client.unstableTopics().unstableTopicsList(request))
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

        assertThat(client.unstableTopics().unstableTopicsListFacets(request))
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

        assertThat(client.unstableTopics().unstableTopicsListRules(request))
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

        assertThat(client.unstableTopics().unstableTopicsListAssignments(request))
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

        assertThat(client.unstableTopics().unstableTopicsListSummaries(request))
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

        assertThatThrownBy(() -> client.unstableTopics().unstableTopicsGet(request))
                .isInstanceOf(LangfuseNotFoundException.class);
    }

    @Test
    void getUnknownFacet() {
        var request = APIUnstableTopicsGetFacetRequest.newBuilder()
                .facetId("missing-facet")
                .build();

        assertThatThrownBy(() -> client.unstableTopics().unstableTopicsGetFacet(request))
                .isInstanceOf(LangfuseNotFoundException.class);
    }

    @Test
    void getUnknownRule() {
        var request = APIUnstableTopicsGetRuleRequest.newBuilder()
                .ruleId("missing-rule")
                .build();

        assertThatThrownBy(() -> client.unstableTopics().unstableTopicsGetRule(request))
                .isInstanceOf(LangfuseNotFoundException.class);
    }
}
