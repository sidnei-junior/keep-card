package com.keepcard.production.presentation;

import com.keepcard.production.application.ProductionDay;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * A day of production. Money is in cents.
 *
 * @param day the day
 * @param quantity units made
 * @param cost what they cost to make
 * @param entries one per product, by name
 */
public record ProductionDayResponse(LocalDate day, long quantity, long cost, List<Entry> entries) {

    /**
     * Maps a day.
     *
     * @param day the day
     * @return the response
     */
    public static ProductionDayResponse from(ProductionDay day) {
        return new ProductionDayResponse(
                day.day(),
                day.quantity(),
                day.cost(),
                day.lines().stream().map(Entry::from).toList());
    }

    /**
     * One product made on the day.
     *
     * @param productId the catalog product
     * @param name current name
     * @param quantity units made
     * @param unitCost cost of one unit when it was recorded
     * @param cost quantity times unit cost
     */
    public record Entry(UUID productId, String name, int quantity, int unitCost, long cost) {

        static Entry from(ProductionDay.Line line) {
            return new Entry(line.productId(), line.name(), line.quantity(), line.unitCost(), line.cost());
        }
    }
}
