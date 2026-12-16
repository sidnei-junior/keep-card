package com.keepcard.production.domain;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Objects;
import java.util.UUID;

/**
 * Units of one product made on a day. The unit cost is copied from the catalog when the entry is first recorded, so
 * a later change of the product's cost does not rewrite past days.
 *
 * @param day the day the units were made
 * @param productId the catalog product
 * @param quantity units made
 * @param unitCost cost to make one unit, in cents
 */
public record ProductionEntry(LocalDate day, UUID productId, int quantity, int unitCost) {

    /** Days are counted in the store's time zone, like purchases. */
    public static final ZoneId STORE_ZONE = ZoneId.of("America/Sao_Paulo");

    /** Most units of one product in a day. */
    public static final int MAX_QUANTITY = 9_999;

    /** Validates the fields. */
    public ProductionEntry {
        Objects.requireNonNull(day, "day");
        Objects.requireNonNull(productId, "productId");
        if (quantity < 1 || quantity > MAX_QUANTITY) {
            throw new IllegalArgumentException("Quantity must be between 1 and " + MAX_QUANTITY);
        }
        if (unitCost < 0) {
            throw new IllegalArgumentException("Unit cost must not be negative");
        }
    }

    /**
     * What these units cost to make.
     *
     * @return quantity times unit cost, in cents
     */
    public long cost() {
        return (long) quantity * unitCost;
    }
}
