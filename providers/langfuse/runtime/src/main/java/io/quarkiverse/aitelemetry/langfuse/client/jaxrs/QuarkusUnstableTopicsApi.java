package io.quarkiverse.aitelemetry.langfuse.client.jaxrs;

import java.time.OffsetDateTime;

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

/**
 * Langfuse Unstable Topics API.
 */
public interface QuarkusUnstableTopicsApi extends io.quarkiverse.aitelemetry.langfuse.api.unstableTopics.UnstableTopicsApi {

    /**
     * Get a topic by its stable ID.
     */
    @GET
    @Path("/api/public/unstable/topics/{topicStableId}")
    @Produces(MediaType.APPLICATION_JSON)
    UnstableTopicWithStatus unstableTopicsGet(
            @PathParam("topicStableId") String topicStableId,
            @QueryParam("fromTimestamp") OffsetDateTime fromTimestamp,
            @QueryParam("toTimestamp") OffsetDateTime toTimestamp);

    @Override
    default UnstableTopicWithStatus unstableTopicsGet(APIUnstableTopicsGetRequest apiRequest) {
        return unstableTopicsGet(apiRequest.topicStableId(), apiRequest.fromTimestamp(), apiRequest.toTimestamp());
    }

    /**
     * Get a topic facet by ID.
     */
    @GET
    @Path("/api/public/unstable/topic-facets/{facetId}")
    @Produces(MediaType.APPLICATION_JSON)
    UnstableTopicFacet unstableTopicsGetFacet(
            @PathParam("facetId") String facetId);

    @Override
    default UnstableTopicFacet unstableTopicsGetFacet(APIUnstableTopicsGetFacetRequest apiRequest) {
        return unstableTopicsGetFacet(apiRequest.facetId());
    }

    /**
     * Get a Topics rule by ID.
     */
    @GET
    @Path("/api/public/unstable/topic-rules/{ruleId}")
    @Produces(MediaType.APPLICATION_JSON)
    UnstableTopicRule unstableTopicsGetRule(
            @PathParam("ruleId") String ruleId);

    @Override
    default UnstableTopicRule unstableTopicsGetRule(APIUnstableTopicsGetRuleRequest apiRequest) {
        return unstableTopicsGetRule(apiRequest.ruleId());
    }

    /**
     * List topics in the project.
     */
    @GET
    @Path("/api/public/unstable/topics")
    @Produces(MediaType.APPLICATION_JSON)
    UnstableTopicList unstableTopicsList(
            @QueryParam("fromTimestamp") OffsetDateTime fromTimestamp,
            @QueryParam("toTimestamp") OffsetDateTime toTimestamp,
            @QueryParam("filter") String filter,
            @QueryParam("orderBy") UnstableTopicsOrderBy orderBy,
            @QueryParam("page") Integer page,
            @QueryParam("limit") Integer limit);

    @Override
    default UnstableTopicList unstableTopicsList(APIUnstableTopicsListRequest apiRequest) {
        return unstableTopicsList(apiRequest.fromTimestamp(), apiRequest.toTimestamp(), apiRequest.filter(),
                apiRequest.orderBy(), apiRequest.page(), apiRequest.limit());
    }

    /**
     * List topic assignments in the requested time window.
     */
    @GET
    @Path("/api/public/unstable/topic-assignments")
    @Produces(MediaType.APPLICATION_JSON)
    UnstableTopicAssignmentList unstableTopicsListAssignments(
            @QueryParam("fromTimestamp") OffsetDateTime fromTimestamp,
            @QueryParam("toTimestamp") OffsetDateTime toTimestamp,
            @QueryParam("filter") String filter,
            @QueryParam("orderBy") UnstableTopicResultsOrderBy orderBy,
            @QueryParam("limit") Integer limit,
            @QueryParam("cursor") String cursor);

    @Override
    default UnstableTopicAssignmentList unstableTopicsListAssignments(APIUnstableTopicsListAssignmentsRequest apiRequest) {
        return unstableTopicsListAssignments(apiRequest.fromTimestamp(), apiRequest.toTimestamp(), apiRequest.filter(),
                apiRequest.orderBy(), apiRequest.limit(), apiRequest.cursor());
    }

    /**
     * List topic facets in the project.
     */
    @GET
    @Path("/api/public/unstable/topic-facets")
    @Produces(MediaType.APPLICATION_JSON)
    UnstableTopicFacetList unstableTopicsListFacets(
            @QueryParam("filter") String filter,
            @QueryParam("page") Integer page,
            @QueryParam("limit") Integer limit);

    @Override
    default UnstableTopicFacetList unstableTopicsListFacets(APIUnstableTopicsListFacetsRequest apiRequest) {
        return unstableTopicsListFacets(apiRequest.filter(), apiRequest.page(), apiRequest.limit());
    }

    /**
     * List Topics rules in the project.
     */
    @GET
    @Path("/api/public/unstable/topic-rules")
    @Produces(MediaType.APPLICATION_JSON)
    UnstableTopicRuleList unstableTopicsListRules(
            @QueryParam("filter") String filter,
            @QueryParam("page") Integer page,
            @QueryParam("limit") Integer limit);

    @Override
    default UnstableTopicRuleList unstableTopicsListRules(APIUnstableTopicsListRulesRequest apiRequest) {
        return unstableTopicsListRules(apiRequest.filter(), apiRequest.page(), apiRequest.limit());
    }

    /**
     * List topic summaries in the requested time window.
     */
    @GET
    @Path("/api/public/unstable/topic-summaries")
    @Produces(MediaType.APPLICATION_JSON)
    UnstableTopicSummaryList unstableTopicsListSummaries(
            @QueryParam("fromTimestamp") OffsetDateTime fromTimestamp,
            @QueryParam("toTimestamp") OffsetDateTime toTimestamp,
            @QueryParam("filter") String filter,
            @QueryParam("truncateSummaries") Boolean truncateSummaries,
            @QueryParam("orderBy") UnstableTopicResultsOrderBy orderBy,
            @QueryParam("limit") Integer limit,
            @QueryParam("cursor") String cursor);

    @Override
    default UnstableTopicSummaryList unstableTopicsListSummaries(APIUnstableTopicsListSummariesRequest apiRequest) {
        return unstableTopicsListSummaries(apiRequest.fromTimestamp(), apiRequest.toTimestamp(), apiRequest.filter(),
                apiRequest.truncateSummaries(), apiRequest.orderBy(), apiRequest.limit(), apiRequest.cursor());
    }
}
