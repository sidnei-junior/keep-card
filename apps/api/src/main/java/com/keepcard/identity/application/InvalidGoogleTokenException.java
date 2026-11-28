package com.keepcard.identity.application;

/** Thrown when a Google ID token is invalid, expired, for another app, or its email is not verified. */
public class InvalidGoogleTokenException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param message what was wrong
     */
    public InvalidGoogleTokenException(String message) {
        super(message);
    }
}
