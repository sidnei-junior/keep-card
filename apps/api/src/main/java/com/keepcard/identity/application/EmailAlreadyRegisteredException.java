package com.keepcard.identity.application;

/** Thrown when signing up with an email that already has an account. */
public class EmailAlreadyRegisteredException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param email the normalized email
     */
    public EmailAlreadyRegisteredException(String email) {
        super("Email already registered: " + email);
    }
}
