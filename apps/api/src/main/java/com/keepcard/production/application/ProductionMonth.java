package com.keepcard.production.application;

import java.time.YearMonth;
import java.util.List;

/**
 * A month of production.
 *
 * @param month the month
 * @param days days with production, newest first
 */
public record ProductionMonth(YearMonth month, List<ProductionDay> days) {

    /**
     * Units made in the month.
     *
     * @return the sum of every day
     */
    public long quantity() {
        return days.stream().mapToLong(ProductionDay::quantity).sum();
    }

    /**
     * What the month's production cost.
     *
     * @return the sum of every day, in cents
     */
    public long cost() {
        return days.stream().mapToLong(ProductionDay::cost).sum();
    }
}
