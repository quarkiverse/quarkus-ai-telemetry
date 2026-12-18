package io.quarkiverse.aitelemetry.langfuse.deployment.otel;

import java.util.Optional;

import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkus.test.QuarkusExtensionTest;

class LangfuseSpanExportDefaultTlsTests extends BaseHttpsSpanExportTests {
    @RegisterExtension
    static final QuarkusExtensionTest extension = httpsExtensionTest(new HttpsLangfuseServer())
            .overrideConfigKey("quarkus.tls.trust-store.pem.certs", HttpsLangfuseServer.TRUST_CERT);

    @Override
    Optional<String> expectedTlsName() {
        return Optional.empty();
    }
}
