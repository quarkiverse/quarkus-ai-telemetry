package io.quarkiverse.aitelemetry.langfuse.deployment;

import static com.github.tomakehurst.wiremock.client.WireMock.absent;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;

import jakarta.inject.Inject;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;

import org.jboss.shrinkwrap.api.ShrinkWrap;
import org.jboss.shrinkwrap.api.spec.JavaArchive;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkiverse.aitelemetry.langfuse.api.LangfuseApi;
import io.quarkiverse.aitelemetry.langfuse.api.model.MembershipResponse;
import io.quarkiverse.aitelemetry.langfuse.api.model.MembershipRole;
import io.quarkiverse.aitelemetry.langfuse.api.organizations.OrganizationsApi.APIOrganizationsGetOrganizationMembershipsRequest;
import io.quarkiverse.aitelemetry.langfuse.config.LangfuseConfig;
import io.quarkus.test.QuarkusExtensionTest;

class QuarkusOrganizationsApiTests extends WiremockAware {
    @RegisterExtension
    static final QuarkusExtensionTest extensionTest = new QuarkusExtensionTest()
            .setArchiveProducer(() -> ShrinkWrap.create(JavaArchive.class))
            .overrideConfigKey("quarkus.ai-telemetry.langfuse.devservices.enabled", "false")
            .overrideRuntimeConfigKey("quarkus.ai-telemetry.langfuse.public-key", "quarkus")
            .overrideRuntimeConfigKey("quarkus.ai-telemetry.langfuse.secret-key", "quarkus")
            .overrideRuntimeConfigKey(LangfuseConfig.BASE_URL_KEY, wiremockUrlForConfig());

    @Inject
    LangfuseApi langfuseApi;

    @BeforeEach
    void beforeEach() {
        resetMappings();
        resetRequests();
    }

    @Test
    void getOrganizationMembershipsWithoutEmail() {
        wiremock().register(
                get(urlPathEqualTo("/api/public/organizations/memberships"))
                        .withHeader(HttpHeaders.ACCEPT, equalTo(MediaType.APPLICATION_JSON))
                        .withQueryParam("email", absent())
                        .willReturn(okJson("""
                                {
                                  "memberships": [
                                    {
                                      "userId": "user-1",
                                      "role": "OWNER",
                                      "email": "ada@example.com",
                                      "name": "Ada Lovelace"
                                    }
                                  ]
                                }
                                """)));

        var request = APIOrganizationsGetOrganizationMembershipsRequest.newBuilder().build();

        assertThat(langfuseApi.organizations().organizationsGetOrganizationMemberships(request).getMemberships())
                .singleElement()
                .satisfies(membership -> {
                    assertThat(membership.getUserId()).isEqualTo("user-1");
                    assertThat(membership.getRole()).isEqualTo(MembershipRole.OWNER);
                });

        var asyncResponse = langfuseApi.asyncOrganizations().organizationsGetOrganizationMemberships(request)
                .toCompletableFuture()
                .join();

        assertThat(asyncResponse.getMemberships())
                .singleElement()
                .extracting(MembershipResponse::getEmail)
                .isEqualTo("ada@example.com");
    }

    @Test
    void getOrganizationMembershipsWithEmail() {
        wiremock().register(
                get(urlPathEqualTo("/api/public/organizations/memberships"))
                        .withHeader(HttpHeaders.ACCEPT, equalTo(MediaType.APPLICATION_JSON))
                        .withQueryParam("email", equalTo("ada@example.com"))
                        .willReturn(okJson("""
                                {
                                  "memberships": [
                                    {
                                      "userId": "user-1",
                                      "role": "ADMIN",
                                      "email": "ada@example.com",
                                      "name": "Ada Lovelace"
                                    }
                                  ]
                                }
                                """)));

        var request = APIOrganizationsGetOrganizationMembershipsRequest.newBuilder()
                .email("ada@example.com")
                .build();

        assertThat(langfuseApi.organizations().organizationsGetOrganizationMemberships(request).getMemberships())
                .singleElement()
                .satisfies(membership -> {
                    assertThat(membership.getEmail()).isEqualTo("ada@example.com");
                    assertThat(membership.getRole()).isEqualTo(MembershipRole.ADMIN);
                });

        var asyncResponse = langfuseApi.asyncOrganizations().organizationsGetOrganizationMemberships(request)
                .toCompletableFuture()
                .join();

        assertThat(asyncResponse.getMemberships())
                .singleElement()
                .extracting(MembershipResponse::getUserId)
                .isEqualTo("user-1");
    }
}
