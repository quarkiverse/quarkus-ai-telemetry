package io.quarkiverse.langfuse.bridge.deployment;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.logging.Level;

import org.jboss.logmanager.ExtLogRecord;
import org.jboss.shrinkwrap.api.ShrinkWrap;
import org.jboss.shrinkwrap.api.spec.JavaArchive;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkus.test.QuarkusExtensionTest;

/**
 * The bridge builds and starts next to {@code quarkus-ai-telemetry-langfuse} (so the deprecated
 * {@code io.quarkiverse.langfuse} capability has a single provider), with the new {@code quarkus.ai-telemetry.langfuse.*}
 * configuration, and warns that the extension moved.
 */
class LangfuseMovedWarningTests {
    @RegisterExtension
    static final QuarkusExtensionTest extensionTest = new QuarkusExtensionTest()
            .setArchiveProducer(() -> ShrinkWrap.create(JavaArchive.class))
            .overrideConfigKey("quarkus.ai-telemetry.langfuse.devservices.enabled", "false")
            .overrideRuntimeConfigKey("quarkus.ai-telemetry.langfuse.base-url", "http://localhost:8080")
            .overrideRuntimeConfigKey("quarkus.ai-telemetry.langfuse.public-key", "pk-lf-test")
            .overrideRuntimeConfigKey("quarkus.ai-telemetry.langfuse.secret-key", "sk-lf-test")
            .setLogRecordPredicate(logRecord -> LangfuseMovedProcessor.class.getName().equals(logRecord.getLoggerName()))
            .assertLogRecords(logRecords -> assertThat(logRecords)
                    .singleElement()
                    .satisfies(logRecord -> assertThat(logRecord.getLevel()).isEqualTo(Level.WARNING))
                    .extracting(logRecord -> ((ExtLogRecord) logRecord).getFormattedMessage())
                    .asString()
                    .isEqualTo(LangfuseMovedProcessor.MOVED_MESSAGE)
                    .doesNotContain("\n")
                    .contains("io.quarkiverse.aitelemetry:quarkus-ai-telemetry-langfuse")
                    .contains("quarkus.ai-telemetry.langfuse")
                    .contains("`quarkus update`")
                    .contains("migrating-from-quarkus-langfuse.html"));

    @Test
    void startsAndWarnsOnce() {
        // The assertions on the build log records run in assertLogRecords; reaching here means the application started
    }
}
