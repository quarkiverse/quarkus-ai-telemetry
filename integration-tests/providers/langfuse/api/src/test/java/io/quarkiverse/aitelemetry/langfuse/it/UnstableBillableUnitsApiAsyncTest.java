package io.quarkiverse.aitelemetry.langfuse.it;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.concurrent.ExecutionException;

import jakarta.inject.Inject;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import io.quarkiverse.aitelemetry.langfuse.api.LangfuseApi;
import io.quarkiverse.aitelemetry.langfuse.api.model.UnstableBillableUnitsGranularity;
import io.quarkiverse.aitelemetry.langfuse.api.unstableBillableUnits.UnstableBillableUnitsApi.APIUnstableBillableUnitsGetRequest;
import io.quarkiverse.aitelemetry.langfuse.client.LangfuseAuthorizationException;
import io.quarkus.test.junit.QuarkusTest;

@QuarkusTest
class UnstableBillableUnitsApiAsyncTest {

    @Inject
    LangfuseApi client;

    @Test
    @Disabled("Requires an organization-scoped API key and the admin-api entitlement")
    void getBillableUnits() {
        var end = OffsetDateTime.now(ZoneOffset.UTC);
        var request = APIUnstableBillableUnitsGetRequest.newBuilder()
                .fromTimestamp(end.minusDays(1))
                .toTimestamp(end)
                .granularity(UnstableBillableUnitsGranularity.DAY)
                .build();

        assertThat(client.asyncUnstableBillableUnits().unstableBillableUnitsGet(request))
                .succeedsWithin(Duration.ofSeconds(5))
                .satisfies(response -> assertThat(response.getData()).isNotNull());
    }

    @Test
    void getBillableUnitsRequiresOrganizationKey() {
        var end = OffsetDateTime.now(ZoneOffset.UTC);
        var request = APIUnstableBillableUnitsGetRequest.newBuilder()
                .fromTimestamp(end.minusDays(1))
                .toTimestamp(end)
                .granularity(UnstableBillableUnitsGranularity.DAY)
                .build();

        assertThat(client.asyncUnstableBillableUnits().unstableBillableUnitsGet(request))
                .failsWithin(Duration.ofSeconds(5))
                .withThrowableOfType(ExecutionException.class)
                .withCauseInstanceOf(LangfuseAuthorizationException.class);
    }
}
