package com.keepcard.identity.application;

/** Thrown when the email or password is wrong; deliberately does not say which. */
public class InvalidCredentialsException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** Creates the exception. */
    public InvalidCredentialsException() {
        super("Invalid email or password");
    }
}
