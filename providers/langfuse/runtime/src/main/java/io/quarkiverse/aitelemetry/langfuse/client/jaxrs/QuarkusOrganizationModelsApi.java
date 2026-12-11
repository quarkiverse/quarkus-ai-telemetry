package io.quarkiverse.aitelemetry.langfuse.client.jaxrs;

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

/**
 * Langfuse Organization Models API.
 */
public interface QuarkusOrganizationModelsApi
        extends io.quarkiverse.aitelemetry.langfuse.api.organizationModels.OrganizationModelsApi {

    /**
     * Delete an organization model by ID.
     */
    @DELETE
    @Path("/api/public/organizations/models/{id}")
    @Produces(MediaType.APPLICATION_JSON)
    DeleteOrganizationModelResponse organizationModelsDelete(
            @PathParam("id") String id);

    @Override
    default DeleteOrganizationModelResponse organizationModelsDelete(APIOrganizationModelsDeleteRequest apiRequest) {
        return organizationModelsDelete(apiRequest.id());
    }

    /**
     * Get an organization model by ID.
     */
    @GET
    @Path("/api/public/organizations/models/{id}")
    @Produces(MediaType.APPLICATION_JSON)
    OrganizationModel organizationModelsGet(
            @PathParam("id") String id);

    @Override
    default OrganizationModel organizationModelsGet(APIOrganizationModelsGetRequest apiRequest) {
        return organizationModelsGet(apiRequest.id());
    }

    /**
     * List model definitions by scope and name.
     */
    @GET
    @Path("/api/public/organizations/models")
    @Produces(MediaType.APPLICATION_JSON)
    PaginatedOrganizationModels organizationModelsList(
            @QueryParam("page") Integer page,
            @QueryParam("limit") Integer limit,
            @QueryParam("scope") OrganizationModelScopeFilter scope,
            @QueryParam("search") String search);

    @Override
    default PaginatedOrganizationModels organizationModelsList(APIOrganizationModelsListRequest apiRequest) {
        return organizationModelsList(apiRequest.page(), apiRequest.limit(), apiRequest.scope(), apiRequest.search());
    }

    /**
     * Create or replace an organization model definition.
     */
    @PUT
    @Path("/api/public/organizations/models")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    OrganizationModel organizationModelsUpsert(
            UpsertOrganizationModelRequest upsertOrganizationModelRequest);

    @Override
    default OrganizationModel organizationModelsUpsert(APIOrganizationModelsUpsertRequest apiRequest) {
        return organizationModelsUpsert(apiRequest.upsertOrganizationModelRequest());
    }
}
