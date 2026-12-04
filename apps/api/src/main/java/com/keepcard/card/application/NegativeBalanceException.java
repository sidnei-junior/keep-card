package com.keepcard.card.application;

import java.util.UUID;

/**
 * Thrown when an edit or cancellation would take back stamps the customer no longer has, for example because they
 * were already spent on a reward.
 */
public class NegativeBalanceException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param customerId the customer
     * @param balance the balance the change would leave, in hundredths
     */
    public NegativeBalanceException(UUID customerId, int balance) {
        super("Change would leave customer " + customerId + " with " + balance + " hundredths of a stamp");
    }
}
