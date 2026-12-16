package com.keepcard.production.application;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * What was made on a day, ready to show.
 *
 * @param day the day
 * @param lines one line per product, by name
 */
public record ProductionDay(LocalDate day, List<Line> lines) {

    /**
     * Units made that day.
     *
     * @return the sum of every line
     */
    public long quantity() {
        return lines.stream().mapToLong(Line::quantity).sum();
    }

    /**
     * What the day's production cost.
     *
     * @return the sum of every line, in cents
     */
    public long cost() {
        return lines.stream().mapToLong(Line::cost).sum();
    }

    /**
     * One product made on the day.
     *
     * @param productId the catalog product
     * @param name current name
     * @param quantity units made
     * @param unitCost cost of one unit when it was recorded, in cents
     */
    public record Line(UUID productId, String name, int quantity, int unitCost) {

        /**
         * What these units cost.
         *
         * @return quantity times unit cost, in cents
         */
        public long cost() {
            return (long) quantity * unitCost;
        }
    }
}
