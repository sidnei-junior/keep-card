package com.keepcard.identity.application;

import java.time.Instant;

/**
 * An access token handed to a client.
 *
 * @param value the encoded token
 * @param expiresAt when it stops being accepted
 */
public record IssuedToken(String value, Instant expiresAt) {}
