package io.quarkiverse.aitelemetry.langfuse.it;

import java.util.List;
import java.util.concurrent.TimeUnit;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.sdk.trace.SpanProcessor;
import io.quarkus.arc.All;

/**
 * Emits a GenAI span and flushes the registered processors, so a test can verify that the exporter works in the
 * running application, including when it is a native executable.
 */
@Path("/otel-export")
public class OtelExportResource {
    private static final AttributeKey<String> GEN_AI_OPERATION_NAME = AttributeKey.stringKey("gen_ai.operation.name");

    private final Tracer tracer;
    private final SpanProcessor processors;

    OtelExportResource(Tracer tracer, @All List<SpanProcessor> processors) {
        this.tracer = tracer;
        this.processors = SpanProcessor.composite(processors);
    }

    @GET
    @Produces(MediaType.TEXT_PLAIN)
    public String export(@QueryParam("name") String spanName) {
        this.tracer.spanBuilder(spanName)
                .setAttribute(GEN_AI_OPERATION_NAME, "chat")
                .startSpan()
                .end();

        return Boolean.toString(processors.forceFlush()
                .join(10, TimeUnit.SECONDS)
                .isSuccess());
    }
}
