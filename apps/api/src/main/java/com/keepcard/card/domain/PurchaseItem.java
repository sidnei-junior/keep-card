package com.keepcard.card.domain;

import java.util.Objects;
import java.util.UUID;

/**
 * One line of a purchase. Name, price and stamp value are copies taken when the product was added, so later
 * catalog changes do not rewrite history or reports.
 *
 * @param productId the catalog product
 * @param productName product name at purchase time
 * @param unitPrice price of one unit in cents at purchase time
 * @param stampValue stamps one unit earns, in hundredths, at purchase time
 * @param quantity units bought
 */
public record PurchaseItem(UUID productId, String productName, int unitPrice, int stampValue, int quantity) {

    /** Most units of one product in a purchase; larger numbers are almost certainly typos. */
    public static final int MAX_QUANTITY = 999;

    /** Validates the fields. */
    public PurchaseItem {
        Objects.requireNonNull(productId, "productId");
        productName = Objects.requireNonNull(productName, "productName").strip();
        if (productName.isEmpty()) {
            throw new IllegalArgumentException("Product name must not be blank");
        }
        if (unitPrice < 0 || stampValue < 0) {
            throw new IllegalArgumentException("Price and stamp value must not be negative");
        }
        if (quantity < 1 || quantity > MAX_QUANTITY) {
            throw new IllegalArgumentException("Quantity must be between 1 and " + MAX_QUANTITY);
        }
    }

    /**
     * Stamps this line earns.
     *
     * @return stamp value times quantity, in hundredths
     */
    public int stamps() {
        return stampValue * quantity;
    }

    /**
     * Amount paid for this line.
     *
     * @return unit price times quantity, in cents
     */
    public int total() {
        return unitPrice * quantity;
    }
}
