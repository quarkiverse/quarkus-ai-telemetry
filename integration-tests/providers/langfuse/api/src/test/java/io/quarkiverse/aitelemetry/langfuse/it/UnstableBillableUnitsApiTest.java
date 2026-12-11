package io.quarkiverse.aitelemetry.langfuse.it;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import jakarta.inject.Inject;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import io.quarkiverse.aitelemetry.langfuse.api.LangfuseApi;
import io.quarkiverse.aitelemetry.langfuse.api.model.UnstableBillableUnitsGranularity;
import io.quarkiverse.aitelemetry.langfuse.api.unstableBillableUnits.UnstableBillableUnitsApi.APIUnstableBillableUnitsGetRequest;
import io.quarkiverse.aitelemetry.langfuse.client.LangfuseAuthorizationException;
import io.quarkus.test.junit.QuarkusTest;

@QuarkusTest
class UnstableBillableUnitsApiTest {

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

        assertThat(client.unstableBillableUnits().unstableBillableUnitsGet(request))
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

        assertThatThrownBy(() -> client.unstableBillableUnits().unstableBillableUnitsGet(request))
                .isInstanceOf(LangfuseAuthorizationException.class);
    }
}
