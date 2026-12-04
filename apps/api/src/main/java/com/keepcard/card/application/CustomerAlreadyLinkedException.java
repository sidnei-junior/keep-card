package com.keepcard.card.application;

import java.util.UUID;

/** Thrown when linking a customer that already has an account; links are final. */
public class CustomerAlreadyLinkedException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param id the linked customer
     */
    public CustomerAlreadyLinkedException(UUID id) {
        super("Customer already linked to an account: " + id);
    }
}
