package com.keepcard.identity.infra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.keepcard.identity.application.GoogleIdentity;
import com.keepcard.identity.application.InvalidGoogleTokenException;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

class GoogleIdTokenVerifierTest {

    private static final String CLIENT_ID = "keepcard-web.apps.googleusercontent.com";
    private static final RSAKey GOOGLE_KEY = generateKey();
    private static final RSAKey OTHER_KEY = generateKey();

    private final GoogleIdTokenVerifier verifier = new GoogleIdTokenVerifier(
            List.of(CLIENT_ID),
            NimbusJwtDecoder.withPublicKey(rsaPublicKey(GOOGLE_KEY)).build());

    @Test
    void acceptsAValidGoogleToken() {
        var token = sign(GOOGLE_KEY, claims(Map.of()));

        assertThat(verifier.isEnabled()).isTrue();
        assertThat(verifier.verify(token)).isEqualTo(new GoogleIdentity("sub-1", "ana@example.com", true, "Ana"));
    }

    @Test
    void usesTheEmailWhenGoogleSendsNoName() {
        var token = sign(GOOGLE_KEY, claims(Map.of("name", " ")));

        assertThat(verifier.verify(token).name()).isEqualTo("ana@example.com");
    }

    static List<Arguments> invalidTokens() {
        return List.of(
                Arguments.of("signed by another key", sign(OTHER_KEY, claims(Map.of()))),
                Arguments.of("another audience", sign(GOOGLE_KEY, claims(Map.of("aud", List.of("other-app"))))),
                Arguments.of("another issuer", sign(GOOGLE_KEY, claims(Map.of("iss", "https://evil.example")))),
                Arguments.of(
                        "expired",
                        sign(
                                GOOGLE_KEY,
                                claims(Map.of(
                                        "iat", Instant.now().minusSeconds(7200),
                                        "exp", Instant.now().minusSeconds(3600))))),
                Arguments.of("not a JWT", "not-a-jwt"));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidTokens")
    void rejectsInvalidTokens(String scenario, String token) {
        assertThatThrownBy(() -> verifier.verify(token)).isInstanceOf(InvalidGoogleTokenException.class);
    }

    @Test
    void isDisabledWithoutClientIds() {
        var disabled = new GoogleIdTokenVerifier(List.of());

        assertThat(disabled.isEnabled()).isFalse();
        assertThatThrownBy(() -> disabled.verify("any")).isInstanceOf(InvalidGoogleTokenException.class);
    }

    private static Map<String, Object> claims(Map<String, Object> overrides) {
        var now = Instant.now();
        var claims = new java.util.HashMap<String, Object>(Map.of(
                "iss",
                "https://accounts.google.com",
                "aud",
                List.of(CLIENT_ID),
                "sub",
                "sub-1",
                "email",
                "ana@example.com",
                "email_verified",
                true,
                "name",
                "Ana",
                "iat",
                now,
                "exp",
                now.plusSeconds(3600)));
        claims.putAll(overrides);
        return claims;
    }

    private static String sign(RSAKey key, Map<String, Object> claims) {
        var encoder = new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(key)));
        var header =
                JwsHeader.with(SignatureAlgorithm.RS256).keyId(key.getKeyID()).build();
        var claimSet = JwtClaimsSet.builder().claims(map -> map.putAll(claims)).build();
        return encoder.encode(JwtEncoderParameters.from(header, claimSet)).getTokenValue();
    }

    private static RSAKey generateKey() {
        try {
            return new RSAKeyGenerator(2048).keyIDFromThumbprint(true).generate();
        } catch (com.nimbusds.jose.JOSEException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static java.security.interfaces.RSAPublicKey rsaPublicKey(RSAKey key) {
        try {
            return key.toRSAPublicKey();
        } catch (com.nimbusds.jose.JOSEException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
