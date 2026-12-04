package com.keepcard.card.application;

import java.util.UUID;

/** Thrown when editing or cancelling a purchase that was already cancelled. */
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
