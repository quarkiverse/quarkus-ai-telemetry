package io.quarkiverse.aitelemetry.langfuse.it;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import jakarta.inject.Inject;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import io.quarkiverse.aitelemetry.langfuse.api.LangfuseApi;
import io.quarkiverse.aitelemetry.langfuse.api.model.PricingTierInput;
import io.quarkiverse.aitelemetry.langfuse.api.model.UpsertOrganizationModelRequest;
import io.quarkiverse.aitelemetry.langfuse.api.organizationModels.OrganizationModelsApi.APIOrganizationModelsDeleteRequest;
import io.quarkiverse.aitelemetry.langfuse.api.organizationModels.OrganizationModelsApi.APIOrganizationModelsGetRequest;
import io.quarkiverse.aitelemetry.langfuse.api.organizationModels.OrganizationModelsApi.APIOrganizationModelsListRequest;
import io.quarkiverse.aitelemetry.langfuse.api.organizationModels.OrganizationModelsApi.APIOrganizationModelsUpsertRequest;
import io.quarkiverse.aitelemetry.langfuse.client.LangfuseAuthorizationException;
import io.quarkus.test.junit.QuarkusTest;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@QuarkusTest
class OrganizationModelsApiTest {

    private static final String MODEL_NAME = "test-org-model-" + UUID.randomUUID();
    private static String modelId;

    @Inject
    LangfuseApi client;

    @Test
    @Order(1)
    @Disabled("Requires an organization-scoped API key and the admin-api entitlement")
    void upsertModel() {
        var request = upsertRequest();

        assertThat(client.organizationModels().organizationModelsUpsert(request))
                .satisfies(created -> {
                    assertThat(created.getId()).isNotBlank();
                    assertThat(created.getModelName()).isEqualTo(MODEL_NAME);
                    modelId = created.getId();
                });
    }

    @Test
    @Order(2)
    @Disabled("Requires an organization-scoped API key and the admin-api entitlement")
    void getModel() {
        var request = APIOrganizationModelsGetRequest.newBuilder()
                .id(modelId)
                .build();

        assertThat(client.organizationModels().organizationModelsGet(request))
                .satisfies(model -> assertThat(model.getModelName()).isEqualTo(MODEL_NAME));
    }

    @Test
    @Order(2)
    @Disabled("Requires an organization-scoped API key and the admin-api entitlement")
    void listModels() {
        var request = APIOrganizationModelsListRequest.newBuilder()
                .search(MODEL_NAME)
                .build();

        assertThat(client.organizationModels().organizationModelsList(request))
                .satisfies(page -> assertThat(page.getData())
                        .singleElement()
                        .satisfies(model -> assertThat(model.getId()).isEqualTo(modelId)));
    }

    @Test
    @Order(3)
    @Disabled("Requires an organization-scoped API key and the admin-api entitlement")
    void deleteModel() {
        var request = APIOrganizationModelsDeleteRequest.newBuilder()
                .id(modelId)
                .build();

        assertThat(client.organizationModels().organizationModelsDelete(request))
                .satisfies(response -> assertThat(response.getMessage()).isNotBlank());
    }

    @Test
    void listModelsRequiresOrganizationKey() {
        var request = APIOrganizationModelsListRequest.newBuilder()
                .build();

        assertThatThrownBy(() -> client.organizationModels().organizationModelsList(request))
                .isInstanceOf(LangfuseAuthorizationException.class);
    }

    @Test
    void getModelRequiresOrganizationKey() {
        var request = APIOrganizationModelsGetRequest.newBuilder()
                .id(UUID.randomUUID().toString())
                .build();

        assertThatThrownBy(() -> client.organizationModels().organizationModelsGet(request))
                .isInstanceOf(LangfuseAuthorizationException.class);
    }

    @Test
    void upsertModelRequiresOrganizationKey() {
        var request = upsertRequest();

        assertThatThrownBy(() -> client.organizationModels().organizationModelsUpsert(request))
                .isInstanceOf(LangfuseAuthorizationException.class);
    }

    @Test
    void deleteModelRequiresOrganizationKey() {
        var request = APIOrganizationModelsDeleteRequest.newBuilder()
                .id(UUID.randomUUID().toString())
                .build();

        assertThatThrownBy(() -> client.organizationModels().organizationModelsDelete(request))
                .isInstanceOf(LangfuseAuthorizationException.class);
    }

    private static APIOrganizationModelsUpsertRequest upsertRequest() {
        var tier = PricingTierInput.builder()
                .name("Standard")
                .isDefault(true)
                .priority(0)
                .conditions(List.of())
                .prices(Map.of("input", 0.001))
                .build();
        var model = UpsertOrganizationModelRequest.builder()
                .modelName(MODEL_NAME)
                .matchPattern("^%s$".formatted(MODEL_NAME))
                .pricingTiers(List.of(tier))
                .build();
        return APIOrganizationModelsUpsertRequest.newBuilder()
                .upsertOrganizationModelRequest(model)
                .build();
    }
}
