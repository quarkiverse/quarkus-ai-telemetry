package io.quarkiverse.aitelemetry.langfuse.deployment.devservices;

import java.util.List;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;

import io.quarkiverse.aitelemetry.langfuse.api.LangfuseApi;
import io.quarkiverse.aitelemetry.langfuse.config.LangfuseConfig;
import io.smallrye.config.Config;

@Path("/connections")
public class LangfuseConnectionResource {
    private final LangfuseConfig config;
    private final LangfuseApi api;

    public LangfuseConnectionResource(LangfuseConfig config, LangfuseApi api) {
        this.config = config;
        this.api = api;
    }

    @GET
    public String describeConnection() {
        var settings = Config.get();
        var source = settings.getConfigValue(LangfuseConfig.BASE_URL_KEY)
                .getSourceName();
        var keysMatchSource = List.of(LangfuseConfig.PUBLIC_KEY, LangfuseConfig.SECRET_KEY)
                .stream()
                .map(settings::getConfigValue)
                .allMatch(value -> source.equals(value.getSourceName()));
        var serviceSettings = List.of("ui", "port", "host", "api.endpoint", "ui.email", "ui.password")
                .stream()
                .filter(key -> settings.isPropertyPresent("langfuse-dev-service.langfuse." + key))
                .count();
        return "%s keysMatchSource=%s serviceSettings=%d %s".formatted(config.baseUrl(), keysMatchSource,
                serviceSettings, source);
    }

    @GET
    @Path("health")
    public String checkProjectAccess() {
        var status = api.health()
                .healthHealth()
                .getStatus();
        var project = api.projects()
                .projectsGet()
                .getData()
                .getFirst();
        return "%s %s".formatted(status, project.getId());
    }
}
