package io.quarkiverse.aitelemetry.langfuse.otel;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

final class LangfuseAuthorization {
    private LangfuseAuthorization() {
    }

    static String basic(String publicKey, String secretKey) {
        var credentials = "%s:%s".formatted(publicKey, secretKey);
        var encoded = Base64.getEncoder()
                .encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
        return "Basic %s".formatted(encoded);
    }
}
