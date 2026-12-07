package io.quarkiverse.langfuse.bridge.deployment;

import org.jboss.logging.Logger;

import io.quarkus.deployment.annotations.BuildStep;
import io.quarkus.deployment.builditem.FeatureBuildItem;

/**
 * Warns on every build that {@code io.quarkiverse.langfuse:quarkus-langfuse} moved.
 * <p>
 * This is all the bridge does: the code and the configuration live in {@code quarkus-ai-telemetry-langfuse}, and the
 * OpenRewrite recipe migrates the project. There is no old-key or old-package compatibility here on purpose (#132 was closed
 * as not planned).
 */
class LangfuseMovedProcessor {
    // The trailing backslashes are line continuations: the text block is one line in the log
    static final String MOVED_MESSAGE = """
            io.quarkiverse.langfuse:quarkus-langfuse has moved to io.quarkiverse.aitelemetry:quarkus-ai-telemetry-langfuse \
            (new config prefix quarkus.ai-telemetry.langfuse, new Java packages). \
            Run `quarkus update` to migrate a project that still has the old coordinates, \
            or the standalone OpenRewrite recipe if it is already on this version: \
            https://docs.quarkiverse.io/quarkus-ai-telemetry/dev/langfuse/migrating-from-quarkus-langfuse.html""";

    private static final Logger LOG = Logger.getLogger(LangfuseMovedProcessor.class);

    // Produces a FeatureBuildItem so the step runs in every build. The spike's ArtifactResultBuildItem production logged
    // nothing in a QuarkusExtensionTest (0 records). The feature also shows the bridge in the "Installed features" line
    @BuildStep
    FeatureBuildItem warnMoved() {
        LOG.warn(MOVED_MESSAGE);
        return new FeatureBuildItem("langfuse-legacy-bridge");
    }
}
