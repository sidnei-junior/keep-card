package com.keepcard.production.application;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

/**
 * Production, stock and the cost of what was sold or handed out as rewards in a month, counting only the chosen
 * products when some were chosen. Money is in cents.
 *
 * @param month the month
 * @param quantity units made in the month
 * @param cost what they cost to make, at the cost copied when each day was recorded
 * @param batches days with production
 * @param stock stock at the end of the last listed day: today for the running month, the month's last day before it
 * @param soldCost units sold in the month times each product's current production cost
 * @param rewards units redeemed in the month and what they cost to make, apart from the sold ones
 * @param days every day of the month up to today, oldest first
 */
public record ProductionInsights(
        YearMonth month,
        long quantity,
        long cost,
        int batches,
        Stock stock,
        long soldCost,
        Rewards rewards,
        List<Day> days) {

    /** Copies the list. */
    public ProductionInsights {
        days = List.copyOf(days);
    }

    /**
     * Units in the freezer: everything made minus everything sold or redeemed. It goes negative when some production
     * was not recorded, which is how the admin learns that the log is missing something.
     *
     * @param quantity units
     * @param value units of each product times its current production cost
     */
    public record Stock(long quantity, long value) {}

    /**
     * Units handed out as rewards. A reward brings no revenue, so its cost lowers the gross profit like a sold unit's.
     *
     * @param quantity units redeemed, cancelled redemptions left out
     * @param cost what they cost to make, at the production costs copied when redeemed
     */
    public record Rewards(long quantity, long cost) {}

    /**
     * One day of the month.
     *
     * @param day the day
     * @param made what was made, one entry per product
     * @param rewards units redeemed on the day
     * @param stock stock at the end of the day
     */
    public record Day(LocalDate day, List<Made> made, Rewards rewards, Stock stock) {

        /** Copies the list. */
        public Day {
            made = List.copyOf(made);
        }
    }

    /**
     * Units of a product made on a day.
     *
     * @param productId the catalog product
     * @param quantity units made
     * @param cost what they cost to make
     */
    public record Made(UUID productId, long quantity, long cost) {}
}
