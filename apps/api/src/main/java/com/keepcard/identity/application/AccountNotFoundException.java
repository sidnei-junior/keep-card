package com.keepcard.identity.application;

import java.util.UUID;

/** Thrown when an authenticated token points to an account that no longer exists. */
public class AccountNotFoundException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param id the missing account id
     */
    public AccountNotFoundException(UUID id) {
        super("Account not found: " + id);
    }
}
