package com.keepcard.card.application;

import java.time.LocalDate;

/** Thrown when a purchase is dated after today in the store's time zone. */
public class PurchaseDateInFutureException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param day the rejected day
     */
    public PurchaseDateInFutureException(LocalDate day) {
        super("Purchase date is in the future: " + day);
    }
}
