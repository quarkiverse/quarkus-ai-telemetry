package io.quarkiverse.aitelemetry.langfuse.client.jaxrs;

import java.time.OffsetDateTime;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

import io.quarkiverse.aitelemetry.langfuse.api.model.UnstableBillableUnitsGranularity;
import io.quarkiverse.aitelemetry.langfuse.api.model.UnstableBillableUnitsResponse;

/**
 * Langfuse Unstable Billable Units API.
 */
public interface QuarkusUnstableBillableUnitsApi
        extends io.quarkiverse.aitelemetry.langfuse.api.unstableBillableUnits.UnstableBillableUnitsApi {

    /**
     * Get billable units by project and UTC time bucket.
     */
    @GET
    @Path("/api/public/unstable/organizations/billable-units")
    @Produces(MediaType.APPLICATION_JSON)
    UnstableBillableUnitsResponse unstableBillableUnitsGet(
            @QueryParam("fromTimestamp") OffsetDateTime fromTimestamp,
            @QueryParam("toTimestamp") OffsetDateTime toTimestamp,
            @QueryParam("granularity") UnstableBillableUnitsGranularity granularity);

    @Override
    default UnstableBillableUnitsResponse unstableBillableUnitsGet(APIUnstableBillableUnitsGetRequest apiRequest) {
        return unstableBillableUnitsGet(apiRequest.fromTimestamp(), apiRequest.toTimestamp(), apiRequest.granularity());
    }
}
