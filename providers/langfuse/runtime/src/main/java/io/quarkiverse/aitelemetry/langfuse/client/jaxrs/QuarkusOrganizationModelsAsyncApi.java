package io.quarkiverse.aitelemetry.langfuse.client.jaxrs;

import java.util.concurrent.CompletionStage;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

import io.quarkiverse.aitelemetry.langfuse.api.model.DeleteOrganizationModelResponse;
import io.quarkiverse.aitelemetry.langfuse.api.model.OrganizationModel;
import io.quarkiverse.aitelemetry.langfuse.api.model.OrganizationModelScopeFilter;
import io.quarkiverse.aitelemetry.langfuse.api.model.PaginatedOrganizationModels;
import io.quarkiverse.aitelemetry.langfuse.api.model.UpsertOrganizationModelRequest;
import io.quarkiverse.aitelemetry.langfuse.api.organizationModels.OrganizationModelsApi.APIOrganizationModelsDeleteRequest;
import io.quarkiverse.aitelemetry.langfuse.api.organizationModels.OrganizationModelsApi.APIOrganizationModelsGetRequest;
import io.quarkiverse.aitelemetry.langfuse.api.organizationModels.OrganizationModelsApi.APIOrganizationModelsListRequest;
import io.quarkiverse.aitelemetry.langfuse.api.organizationModels.OrganizationModelsApi.APIOrganizationModelsUpsertRequest;

/**
 * Langfuse Organization Models asynchronous API.
 */
public interface QuarkusOrganizationModelsAsyncApi
        extends io.quarkiverse.aitelemetry.langfuse.api.organizationModels.async.OrganizationModelsApi {

    /**
     * Delete an organization model by ID.
     */
    @DELETE
    @Path("/api/public/organizations/models/{id}")
    @Produces(MediaType.APPLICATION_JSON)
    CompletionStage<DeleteOrganizationModelResponse> organizationModelsDelete(
            @PathParam("id") String id);

    @Override
    default CompletionStage<DeleteOrganizationModelResponse> organizationModelsDelete(
            APIOrganizationModelsDeleteRequest apiRequest) {
        return organizationModelsDelete(apiRequest.id());
    }

    /**
     * Get an organization model by ID.
     */
    @GET
    @Path("/api/public/organizations/models/{id}")
    @Produces(MediaType.APPLICATION_JSON)
    CompletionStage<OrganizationModel> organizationModelsGet(
            @PathParam("id") String id);

    @Override
    default CompletionStage<OrganizationModel> organizationModelsGet(APIOrganizationModelsGetRequest apiRequest) {
        return organizationModelsGet(apiRequest.id());
    }

    /**
     * List model definitions by scope and name.
     */
    @GET
    @Path("/api/public/organizations/models")
    @Produces(MediaType.APPLICATION_JSON)
    CompletionStage<PaginatedOrganizationModels> organizationModelsList(
            @QueryParam("page") Integer page,
            @QueryParam("limit") Integer limit,
            @QueryParam("scope") OrganizationModelScopeFilter scope,
            @QueryParam("search") String search);

    @Override
    default CompletionStage<PaginatedOrganizationModels> organizationModelsList(APIOrganizationModelsListRequest apiRequest) {
        return organizationModelsList(apiRequest.page(), apiRequest.limit(), apiRequest.scope(), apiRequest.search());
    }

    /**
     * Create or replace an organization model definition.
     */
    @PUT
    @Path("/api/public/organizations/models")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    CompletionStage<OrganizationModel> organizationModelsUpsert(
            UpsertOrganizationModelRequest upsertOrganizationModelRequest);

    @Override
    default CompletionStage<OrganizationModel> organizationModelsUpsert(APIOrganizationModelsUpsertRequest apiRequest) {
        return organizationModelsUpsert(apiRequest.upsertOrganizationModelRequest());
    }
}
