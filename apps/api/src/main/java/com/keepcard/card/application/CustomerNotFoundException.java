package com.keepcard.card.application;

import java.util.UUID;

/** Thrown when a customer id does not exist. */
public class CustomerNotFoundException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param id the unknown id
     */
    public CustomerNotFoundException(UUID id) {
        super("Customer not found: " + id);
    }
}
