package com.keepcard.identity.infra;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Authentication settings under {@code keepcard.auth}.
 *
 * @param jwtSecret HMAC key for signing access tokens; at least 32 bytes
 * @param customerTokenTtl how long a customer token is valid
 * @param adminTokenTtl how long an admin token is valid
 */
@ConfigurationProperties("keepcard.auth")
public record AuthProperties(String jwtSecret, Duration customerTokenTtl, Duration adminTokenTtl) {

    /** Shortest secret accepted for HMAC-SHA256. */
    public static final int MINIMUM_SECRET_BYTES = 32;

    /** Rejects secrets too short for HMAC-SHA256. */
    public AuthProperties {
        if (jwtSecret == null || jwtSecret.getBytes(StandardCharsets.UTF_8).length < MINIMUM_SECRET_BYTES) {
            throw new IllegalArgumentException(
                    "keepcard.auth.jwt-secret must have at least " + MINIMUM_SECRET_BYTES + " bytes");
        }
    }
}
