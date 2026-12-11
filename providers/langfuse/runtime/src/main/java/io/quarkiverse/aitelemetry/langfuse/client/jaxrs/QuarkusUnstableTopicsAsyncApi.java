package io.quarkiverse.aitelemetry.langfuse.client.jaxrs;

import java.time.OffsetDateTime;
import java.util.concurrent.CompletionStage;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

import io.quarkiverse.aitelemetry.langfuse.api.model.UnstableTopicAssignmentList;
import io.quarkiverse.aitelemetry.langfuse.api.model.UnstableTopicFacet;
import io.quarkiverse.aitelemetry.langfuse.api.model.UnstableTopicFacetList;
import io.quarkiverse.aitelemetry.langfuse.api.model.UnstableTopicList;
import io.quarkiverse.aitelemetry.langfuse.api.model.UnstableTopicResultsOrderBy;
import io.quarkiverse.aitelemetry.langfuse.api.model.UnstableTopicRule;
import io.quarkiverse.aitelemetry.langfuse.api.model.UnstableTopicRuleList;
import io.quarkiverse.aitelemetry.langfuse.api.model.UnstableTopicSummaryList;
import io.quarkiverse.aitelemetry.langfuse.api.model.UnstableTopicWithStatus;
import io.quarkiverse.aitelemetry.langfuse.api.model.UnstableTopicsOrderBy;
import io.quarkiverse.aitelemetry.langfuse.api.unstableTopics.UnstableTopicsApi.APIUnstableTopicsGetFacetRequest;
import io.quarkiverse.aitelemetry.langfuse.api.unstableTopics.UnstableTopicsApi.APIUnstableTopicsGetRequest;
import io.quarkiverse.aitelemetry.langfuse.api.unstableTopics.UnstableTopicsApi.APIUnstableTopicsGetRuleRequest;
import io.quarkiverse.aitelemetry.langfuse.api.unstableTopics.UnstableTopicsApi.APIUnstableTopicsListAssignmentsRequest;
import io.quarkiverse.aitelemetry.langfuse.api.unstableTopics.UnstableTopicsApi.APIUnstableTopicsListFacetsRequest;
import io.quarkiverse.aitelemetry.langfuse.api.unstableTopics.UnstableTopicsApi.APIUnstableTopicsListRequest;
import io.quarkiverse.aitelemetry.langfuse.api.unstableTopics.UnstableTopicsApi.APIUnstableTopicsListRulesRequest;
import io.quarkiverse.aitelemetry.langfuse.api.unstableTopics.UnstableTopicsApi.APIUnstableTopicsListSummariesRequest;

/**
 * Langfuse Unstable Topics asynchronous API.
 */
public interface QuarkusUnstableTopicsAsyncApi
        extends io.quarkiverse.aitelemetry.langfuse.api.unstableTopics.async.UnstableTopicsApi {

    /**
     * Get a topic by its stable ID.
     */
    @GET
    @Path("/api/public/unstable/topics/{topicStableId}")
    @Produces(MediaType.APPLICATION_JSON)
    CompletionStage<UnstableTopicWithStatus> unstableTopicsGet(
            @PathParam("topicStableId") String topicStableId,
            @QueryParam("fromTimestamp") OffsetDateTime fromTimestamp,
            @QueryParam("toTimestamp") OffsetDateTime toTimestamp);

    @Override
    default CompletionStage<UnstableTopicWithStatus> unstableTopicsGet(APIUnstableTopicsGetRequest apiRequest) {
        return unstableTopicsGet(apiRequest.topicStableId(), apiRequest.fromTimestamp(), apiRequest.toTimestamp());
    }

    /**
     * Get a topic facet by ID.
     */
    @GET
    @Path("/api/public/unstable/topic-facets/{facetId}")
    @Produces(MediaType.APPLICATION_JSON)
    CompletionStage<UnstableTopicFacet> unstableTopicsGetFacet(
            @PathParam("facetId") String facetId);

    @Override
    default CompletionStage<UnstableTopicFacet> unstableTopicsGetFacet(APIUnstableTopicsGetFacetRequest apiRequest) {
        return unstableTopicsGetFacet(apiRequest.facetId());
    }

    /**
     * Get a Topics rule by ID.
     */
    @GET
    @Path("/api/public/unstable/topic-rules/{ruleId}")
    @Produces(MediaType.APPLICATION_JSON)
    CompletionStage<UnstableTopicRule> unstableTopicsGetRule(
            @PathParam("ruleId") String ruleId);

    @Override
    default CompletionStage<UnstableTopicRule> unstableTopicsGetRule(APIUnstableTopicsGetRuleRequest apiRequest) {
        return unstableTopicsGetRule(apiRequest.ruleId());
    }

    /**
     * List topics in the project.
     */
    @GET
    @Path("/api/public/unstable/topics")
    @Produces(MediaType.APPLICATION_JSON)
    CompletionStage<UnstableTopicList> unstableTopicsList(
            @QueryParam("fromTimestamp") OffsetDateTime fromTimestamp,
            @QueryParam("toTimestamp") OffsetDateTime toTimestamp,
            @QueryParam("filter") String filter,
            @QueryParam("orderBy") UnstableTopicsOrderBy orderBy,
            @QueryParam("page") Integer page,
            @QueryParam("limit") Integer limit);

    @Override
    default CompletionStage<UnstableTopicList> unstableTopicsList(APIUnstableTopicsListRequest apiRequest) {
        return unstableTopicsList(apiRequest.fromTimestamp(), apiRequest.toTimestamp(), apiRequest.filter(),
                apiRequest.orderBy(), apiRequest.page(), apiRequest.limit());
    }

    /**
     * List topic assignments in the requested time window.
     */
    @GET
    @Path("/api/public/unstable/topic-assignments")
    @Produces(MediaType.APPLICATION_JSON)
    CompletionStage<UnstableTopicAssignmentList> unstableTopicsListAssignments(
            @QueryParam("fromTimestamp") OffsetDateTime fromTimestamp,
            @QueryParam("toTimestamp") OffsetDateTime toTimestamp,
            @QueryParam("filter") String filter,
            @QueryParam("orderBy") UnstableTopicResultsOrderBy orderBy,
            @QueryParam("limit") Integer limit,
            @QueryParam("cursor") String cursor);

    @Override
    default CompletionStage<UnstableTopicAssignmentList> unstableTopicsListAssignments(
            APIUnstableTopicsListAssignmentsRequest apiRequest) {
        return unstableTopicsListAssignments(apiRequest.fromTimestamp(), apiRequest.toTimestamp(), apiRequest.filter(),
                apiRequest.orderBy(), apiRequest.limit(), apiRequest.cursor());
    }

    /**
     * List topic facets in the project.
     */
    @GET
    @Path("/api/public/unstable/topic-facets")
    @Produces(MediaType.APPLICATION_JSON)
    CompletionStage<UnstableTopicFacetList> unstableTopicsListFacets(
            @QueryParam("filter") String filter,
            @QueryParam("page") Integer page,
            @QueryParam("limit") Integer limit);

    @Override
    default CompletionStage<UnstableTopicFacetList> unstableTopicsListFacets(APIUnstableTopicsListFacetsRequest apiRequest) {
        return unstableTopicsListFacets(apiRequest.filter(), apiRequest.page(), apiRequest.limit());
    }

    /**
     * List Topics rules in the project.
     */
    @GET
    @Path("/api/public/unstable/topic-rules")
    @Produces(MediaType.APPLICATION_JSON)
    CompletionStage<UnstableTopicRuleList> unstableTopicsListRules(
            @QueryParam("filter") String filter,
            @QueryParam("page") Integer page,
            @QueryParam("limit") Integer limit);

    @Override
    default CompletionStage<UnstableTopicRuleList> unstableTopicsListRules(APIUnstableTopicsListRulesRequest apiRequest) {
        return unstableTopicsListRules(apiRequest.filter(), apiRequest.page(), apiRequest.limit());
    }

    /**
     * List topic summaries in the requested time window.
     */
    @GET
    @Path("/api/public/unstable/topic-summaries")
    @Produces(MediaType.APPLICATION_JSON)
    CompletionStage<UnstableTopicSummaryList> unstableTopicsListSummaries(
            @QueryParam("fromTimestamp") OffsetDateTime fromTimestamp,
            @QueryParam("toTimestamp") OffsetDateTime toTimestamp,
            @QueryParam("filter") String filter,
            @QueryParam("truncateSummaries") Boolean truncateSummaries,
            @QueryParam("orderBy") UnstableTopicResultsOrderBy orderBy,
            @QueryParam("limit") Integer limit,
            @QueryParam("cursor") String cursor);

    @Override
    default CompletionStage<UnstableTopicSummaryList> unstableTopicsListSummaries(
            APIUnstableTopicsListSummariesRequest apiRequest) {
        return unstableTopicsListSummaries(apiRequest.fromTimestamp(), apiRequest.toTimestamp(), apiRequest.filter(),
                apiRequest.truncateSummaries(), apiRequest.orderBy(), apiRequest.limit(), apiRequest.cursor());
    }
}
