package io.quarkiverse.aitelemetry.core.otel;

import io.opentelemetry.sdk.trace.SpanProcessor;
import io.quarkus.arc.BeanCreator;
import io.quarkus.arc.SyntheticCreationalContext;
import io.quarkus.opentelemetry.runtime.config.runtime.OTelRuntimeConfig;

/**
 * Internal ArC creator for the single application-wide conversation ID processor.
 */
public final class ConversationIdProcessorCreator implements BeanCreator<SpanProcessor> {
    /**
     * @param context the synthetic bean creation context
     * @return a start-only processor or a no-op when the SDK is disabled
     */
    @Override
    public SpanProcessor create(SyntheticCreationalContext<SpanProcessor> context) {
        var config = context.getInjectedReference(OTelRuntimeConfig.class);
        return config.sdkDisabled() ? SpanProcessor.composite() : new ConversationIdProcessor();
    }
}
