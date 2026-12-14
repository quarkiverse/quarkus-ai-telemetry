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
import io.quarkiverse.aitelemetry.langfuse.api.model.UnstableTopicMap;
import io.quarkiverse.aitelemetry.langfuse.api.model.UnstableTopicMapKind;
import io.quarkiverse.aitelemetry.langfuse.api.model.UnstableTopicMapList;
import io.quarkiverse.aitelemetry.langfuse.api.model.UnstableTopicResultsOrderBy;
import io.quarkiverse.aitelemetry.langfuse.api.model.UnstableTopicSummaryList;
import io.quarkiverse.aitelemetry.langfuse.api.model.UnstableTopicWithStatus;
import io.quarkiverse.aitelemetry.langfuse.api.model.UnstableTopicsOrderBy;
import io.quarkiverse.aitelemetry.langfuse.api.unstableTopics.UnstableTopicsApi.APIUnstableTopicsGetFacetRequest;
import io.quarkiverse.aitelemetry.langfuse.api.unstableTopics.UnstableTopicsApi.APIUnstableTopicsGetMapRequest;
import io.quarkiverse.aitelemetry.langfuse.api.unstableTopics.UnstableTopicsApi.APIUnstableTopicsGetRequest;
import io.quarkiverse.aitelemetry.langfuse.api.unstableTopics.UnstableTopicsApi.APIUnstableTopicsListAssignmentsRequest;
import io.quarkiverse.aitelemetry.langfuse.api.unstableTopics.UnstableTopicsApi.APIUnstableTopicsListFacetsRequest;
import io.quarkiverse.aitelemetry.langfuse.api.unstableTopics.UnstableTopicsApi.APIUnstableTopicsListMapsRequest;
import io.quarkiverse.aitelemetry.langfuse.api.unstableTopics.UnstableTopicsApi.APIUnstableTopicsListRequest;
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
            @QueryParam("toTimestamp") OffsetDateTime toTimestamp,
            @QueryParam("mapId") String mapId,
            @QueryParam("mapName") String mapName,
            @QueryParam("mapKind") UnstableTopicMapKind mapKind);

    @Override
    default CompletionStage<UnstableTopicWithStatus> unstableTopicsGet(APIUnstableTopicsGetRequest apiRequest) {
        return unstableTopicsGet(apiRequest.topicStableId(), apiRequest.fromTimestamp(), apiRequest.toTimestamp(),
                apiRequest.mapId(), apiRequest.mapName(), apiRequest.mapKind());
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
     * Get a topic map by ID.
     */
    @GET
    @Path("/api/public/unstable/topic-maps/{mapId}")
    @Produces(MediaType.APPLICATION_JSON)
    CompletionStage<UnstableTopicMap> unstableTopicsGetMap(
            @PathParam("mapId") String mapId);

    @Override
    default CompletionStage<UnstableTopicMap> unstableTopicsGetMap(APIUnstableTopicsGetMapRequest apiRequest) {
        return unstableTopicsGetMap(apiRequest.mapId());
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
            @QueryParam("mapId") String mapId,
            @QueryParam("mapName") String mapName,
            @QueryParam("mapKind") UnstableTopicMapKind mapKind,
            @QueryParam("facetId") String facetId,
            @QueryParam("facetName") String facetName,
            @QueryParam("filter") String filter,
            @QueryParam("orderBy") UnstableTopicsOrderBy orderBy,
            @QueryParam("page") Integer page,
            @QueryParam("limit") Integer limit);

    @Override
    default CompletionStage<UnstableTopicList> unstableTopicsList(APIUnstableTopicsListRequest apiRequest) {
        return unstableTopicsList(apiRequest.fromTimestamp(), apiRequest.toTimestamp(), apiRequest.mapId(),
                apiRequest.mapName(), apiRequest.mapKind(), apiRequest.facetId(), apiRequest.facetName(), apiRequest.filter(),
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
            @QueryParam("mapId") String mapId,
            @QueryParam("mapName") String mapName,
            @QueryParam("mapKind") UnstableTopicMapKind mapKind,
            @QueryParam("facetId") String facetId,
            @QueryParam("facetName") String facetName,
            @QueryParam("topicStableId") String topicStableId,
            @QueryParam("topicName") String topicName,
            @QueryParam("traceId") String traceId,
            @QueryParam("status") String status,
            @QueryParam("filter") String filter,
            @QueryParam("orderBy") UnstableTopicResultsOrderBy orderBy,
            @QueryParam("limit") Integer limit,
            @QueryParam("cursor") String cursor);

    @Override
    default CompletionStage<UnstableTopicAssignmentList> unstableTopicsListAssignments(
            APIUnstableTopicsListAssignmentsRequest apiRequest) {
        return unstableTopicsListAssignments(apiRequest.fromTimestamp(), apiRequest.toTimestamp(), apiRequest.mapId(),
                apiRequest.mapName(), apiRequest.mapKind(), apiRequest.facetId(), apiRequest.facetName(),
                apiRequest.topicStableId(), apiRequest.topicName(), apiRequest.traceId(), apiRequest.status(),
                apiRequest.filter(), apiRequest.orderBy(), apiRequest.limit(), apiRequest.cursor());
    }

    /**
     * List topic facets in the project.
     */
    @GET
    @Path("/api/public/unstable/topic-facets")
    @Produces(MediaType.APPLICATION_JSON)
    CompletionStage<UnstableTopicFacetList> unstableTopicsListFacets(
            @QueryParam("name") String name,
            @QueryParam("active") Boolean active,
            @QueryParam("filter") String filter,
            @QueryParam("page") Integer page,
            @QueryParam("limit") Integer limit);

    @Override
    default CompletionStage<UnstableTopicFacetList> unstableTopicsListFacets(APIUnstableTopicsListFacetsRequest apiRequest) {
        return unstableTopicsListFacets(apiRequest.name(), apiRequest.active(), apiRequest.filter(), apiRequest.page(),
                apiRequest.limit());
    }

    /**
     * List topic maps in the project.
     */
    @GET
    @Path("/api/public/unstable/topic-maps")
    @Produces(MediaType.APPLICATION_JSON)
    CompletionStage<UnstableTopicMapList> unstableTopicsListMaps(
            @QueryParam("kind") UnstableTopicMapKind kind,
            @QueryParam("name") String name,
            @QueryParam("enabled") Boolean enabled,
            @QueryParam("status") String status,
            @QueryParam("filter") String filter,
            @QueryParam("page") Integer page,
            @QueryParam("limit") Integer limit);

    @Override
    default CompletionStage<UnstableTopicMapList> unstableTopicsListMaps(APIUnstableTopicsListMapsRequest apiRequest) {
        return unstableTopicsListMaps(apiRequest.kind(), apiRequest.name(), apiRequest.enabled(), apiRequest.status(),
                apiRequest.filter(), apiRequest.page(), apiRequest.limit());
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
            @QueryParam("mapId") String mapId,
            @QueryParam("mapName") String mapName,
            @QueryParam("mapKind") UnstableTopicMapKind mapKind,
            @QueryParam("facetId") String facetId,
            @QueryParam("facetName") String facetName,
            @QueryParam("topicStableId") String topicStableId,
            @QueryParam("topicName") String topicName,
            @QueryParam("traceId") String traceId,
            @QueryParam("state") String state,
            @QueryParam("assignmentStatus") String assignmentStatus,
            @QueryParam("filter") String filter,
            @QueryParam("truncateSummaries") Boolean truncateSummaries,
            @QueryParam("orderBy") UnstableTopicResultsOrderBy orderBy,
            @QueryParam("limit") Integer limit,
            @QueryParam("cursor") String cursor);

    @Override
    default CompletionStage<UnstableTopicSummaryList> unstableTopicsListSummaries(
            APIUnstableTopicsListSummariesRequest apiRequest) {
        return unstableTopicsListSummaries(apiRequest.fromTimestamp(), apiRequest.toTimestamp(), apiRequest.mapId(),
                apiRequest.mapName(), apiRequest.mapKind(), apiRequest.facetId(), apiRequest.facetName(),
                apiRequest.topicStableId(), apiRequest.topicName(), apiRequest.traceId(), apiRequest.state(),
                apiRequest.assignmentStatus(), apiRequest.filter(), apiRequest.truncateSummaries(), apiRequest.orderBy(),
                apiRequest.limit(), apiRequest.cursor());
    }
}
