package com.keepcard.card.application;

import java.util.UUID;

/** Thrown when linking a customer to an account id that does not exist. */
public class UnknownAccountException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param id the unknown account id
     */
    public UnknownAccountException(UUID id) {
        super("Account not found: " + id);
    }
}
