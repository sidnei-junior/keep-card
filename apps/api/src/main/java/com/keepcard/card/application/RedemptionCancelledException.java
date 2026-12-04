package com.keepcard.card.application;

import java.util.UUID;

/** Thrown when cancelling a redemption that was already cancelled. */
public class RedemptionCancelledException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param id the redemption
     */
    public RedemptionCancelledException(UUID id) {
        super("Redemption is cancelled: " + id);
    }
}
