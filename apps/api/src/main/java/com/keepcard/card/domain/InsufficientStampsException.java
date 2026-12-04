package com.keepcard.card.domain;

/** Thrown when a customer does not have enough stamps for a reward. */
public class InsufficientStampsException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** Stamps the reward costs, in hundredths. */
    private final int cost;

    /** Stamps the customer can spend, in hundredths. */
    private final int available;

    /**
     * Creates the exception.
     *
     * @param cost stamps the reward costs, in hundredths
     * @param available stamps the customer can spend, in hundredths
     */
    public InsufficientStampsException(int cost, int available) {
        super("Reward costs " + cost + " hundredths of a stamp but only " + available + " are available");
        this.cost = cost;
        this.available = available;
    }

    /**
     * Stamps the reward costs.
     *
     * @return hundredths of a stamp
     */
    public int cost() {
        return cost;
    }

    /**
     * Stamps the customer can spend.
     *
     * @return hundredths of a stamp
     */
    public int available() {
        return available;
    }
}
