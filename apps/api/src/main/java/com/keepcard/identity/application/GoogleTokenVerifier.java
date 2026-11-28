package com.keepcard.identity.application;

/** Verifies Google ID tokens sent by the apps. */
public interface GoogleTokenVerifier {

    /**
     * Tells whether Google sign-in is configured (client ids are set).
     *
     * @return {@code true} when tokens can be verified
     */
    boolean isEnabled();

    /**
     * Verifies signature, issuer, audience and expiry of a Google ID token.
     *
     * @param idToken the encoded token
     * @return its claims
     * @throws InvalidGoogleTokenException when the token is not valid for keep-card
     */
    GoogleIdentity verify(String idToken);
}
