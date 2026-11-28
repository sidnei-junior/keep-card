package com.keepcard.identity.application;

/** Thrown when Google sign-in is used but no Google client id is configured. */
public class GoogleSignInDisabledException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** Creates the exception. */
    public GoogleSignInDisabledException() {
        super("Google sign-in is not configured");
    }
}
