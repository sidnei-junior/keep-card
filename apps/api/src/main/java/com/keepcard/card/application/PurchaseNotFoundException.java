package com.keepcard.card.application;

import java.util.UUID;

/** Thrown when a purchase id does not exist. */
public class PurchaseNotFoundException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param id the unknown id
     */
    public PurchaseNotFoundException(UUID id) {
        super("Purchase not found: " + id);
    }
}
