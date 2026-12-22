package com.keepcard.card.application;

import java.util.UUID;

/** Thrown when changing a purchase that was already cancelled: editing, cancelling or checking its payment. */
public class PurchaseCancelledException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param id the cancelled purchase
     */
    public PurchaseCancelledException(UUID id) {
        super("Purchase is cancelled: " + id);
    }
}
