package com.keepcard.identity.infra;

import com.keepcard.identity.application.GoogleIdentity;
import com.keepcard.identity.application.GoogleTokenVerifier;
import com.keepcard.identity.application.InvalidGoogleTokenException;
import java.util.List;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

/**
 * Verifies Google ID tokens against Google's public keys, accepting only tokens issued for one of the configured
 * client ids (web, Android, iOS).
 */
public class GoogleIdTokenVerifier implements GoogleTokenVerifier {

    /** Where Google publishes its signing keys. */
    public static final String GOOGLE_JWK_SET_URI = "https://www.googleapis.com/oauth2/v3/certs";

    /** Issuers Google uses in ID tokens. */
    public static final Set<String> GOOGLE_ISSUERS = Set.of("accounts.google.com", "https://accounts.google.com");

    private final Set<String> clientIds;
    private final @Nullable JwtDecoder decoder;

    /**
     * Creates a verifier that downloads Google's keys.
     *
     * @param clientIds accepted audiences; empty disables Google sign-in
     */
    public GoogleIdTokenVerifier(List<String> clientIds) {
        this(
                clientIds,
                clientIds.isEmpty()
                        ? null
                        : NimbusJwtDecoder.withJwkSetUri(GOOGLE_JWK_SET_URI).build());
    }

    /**
     * Creates a verifier with a given decoder, e.g. one with a test key.
     *
     * @param clientIds accepted audiences; empty disables Google sign-in
     * @param decoder decoder that checks the signature, or {@code null} when disabled
     */
    public GoogleIdTokenVerifier(List<String> clientIds, @Nullable NimbusJwtDecoder decoder) {
        this.clientIds = Set.copyOf(clientIds);
        if (decoder != null) {
            decoder.setJwtValidator(validator(this.clientIds));
        }
        this.decoder = decoder;
    }

    @Override
    public boolean isEnabled() {
        return decoder != null;
    }

    @Override
    public GoogleIdentity verify(String idToken) {
        if (decoder == null) {
            throw new InvalidGoogleTokenException("Google sign-in is not configured");
        }
        Jwt jwt;
        try {
            jwt = decoder.decode(idToken);
        } catch (JwtException exception) {
            throw new InvalidGoogleTokenException(exception.getMessage());
        }
        var email = jwt.getClaimAsString("email");
        if (email == null) {
            throw new InvalidGoogleTokenException("Google token has no email");
        }
        var name = jwt.getClaimAsString("name");
        return new GoogleIdentity(
                jwt.getSubject(),
                email,
                Boolean.TRUE.equals(jwt.getClaimAsBoolean("email_verified")),
                name == null || name.isBlank() ? email : name);
    }

    private static OAuth2TokenValidator<Jwt> validator(Set<String> clientIds) {
        OAuth2TokenValidator<Jwt> issuer = jwt -> result(
                jwt.getIssuer() != null
                        && GOOGLE_ISSUERS.contains(jwt.getIssuer().toString()),
                "Unexpected issuer");
        OAuth2TokenValidator<Jwt> audience = jwt -> result(
                jwt.getAudience() != null && jwt.getAudience().stream().anyMatch(clientIds::contains),
                "Token was issued for another client");
        return new DelegatingOAuth2TokenValidator<>(new JwtTimestampValidator(), issuer, audience);
    }

    private static OAuth2TokenValidatorResult result(boolean valid, String message) {
        return valid
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", message, null));
    }
}
