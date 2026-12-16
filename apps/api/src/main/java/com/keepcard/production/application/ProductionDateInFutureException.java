package com.keepcard.production.application;

import java.time.LocalDate;

/** Thrown when a production day is after today in the store's time zone. */
public class ProductionDateInFutureException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param day the rejected day
     */
    public ProductionDateInFutureException(LocalDate day) {
        super("Production day is in the future: " + day);
    }
}
