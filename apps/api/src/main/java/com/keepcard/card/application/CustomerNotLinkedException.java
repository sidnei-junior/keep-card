package com.keepcard.card.application;

import java.util.UUID;

/** Thrown when a reward is redeemed for a customer without an account; only linked customers redeem. */
public class CustomerNotLinkedException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param id the anonymous customer
     */
    public CustomerNotLinkedException(UUID id) {
        super("Customer has no account: " + id);
    }
}
