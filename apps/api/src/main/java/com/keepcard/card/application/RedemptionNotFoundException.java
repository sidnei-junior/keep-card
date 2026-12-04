package com.keepcard.card.application;

import java.util.UUID;

/** Thrown when a redemption id does not exist. */
public class RedemptionNotFoundException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param id the unknown id
     */
    public RedemptionNotFoundException(UUID id) {
        super("Redemption not found: " + id);
    }
}
