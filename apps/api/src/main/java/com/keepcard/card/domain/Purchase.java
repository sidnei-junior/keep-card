package com.keepcard.card.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Products a customer bought on one day, registered by an admin. A purchase is never deleted: edits replace its
 * items and date, and a cancellation keeps it as {@link Status#CANCELLED}; the stamp ledger records every change.
 *
 * @param id purchase id
 * @param customerId the buyer
 * @param purchasedOn the day of the purchase in the store's time zone
 * @param items the lines, one per product
 * @param status whether it still counts
 * @param createdAt when it was registered
 * @param updatedAt last edit or cancellation
 */
public record Purchase(
        UUID id,
        UUID customerId,
        LocalDate purchasedOn,
        List<PurchaseItem> items,
        Status status,
        Instant createdAt,
        Instant updatedAt) {

    /** Most lines in one purchase. */
    public static final int MAX_ITEMS = 50;

    /** Where the store is; purchase days and "today" are counted in this zone. */
    public static final ZoneId STORE_ZONE = ZoneId.of("America/Sao_Paulo");

    /** Whether a purchase still counts. */
    public enum Status {
        /** Counts for stamps and reports. */
        ACTIVE,
        /** Cancelled by an admin; kept for history, its stamps reversed. */
        CANCELLED
    }

    /** Validates the fields. */
    public Purchase {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(customerId, "customerId");
        Objects.requireNonNull(purchasedOn, "purchasedOn");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
        items = List.copyOf(items);
        if (items.isEmpty() || items.size() > MAX_ITEMS) {
            throw new IllegalArgumentException("A purchase must have 1 to " + MAX_ITEMS + " items");
        }
        var products = new HashSet<UUID>();
        for (var item : items) {
            if (!products.add(item.productId())) {
                throw new IllegalArgumentException("Each product appears once per purchase: " + item.productId());
            }
        }
    }

    /**
     * Registers a new purchase.
     *
     * @param customerId the buyer
     * @param purchasedOn the day of the purchase
     * @param items the lines
     * @param now registration time
     * @return the active purchase
     */
    public static Purchase register(UUID customerId, LocalDate purchasedOn, List<PurchaseItem> items, Instant now) {
        return new Purchase(UUID.randomUUID(), customerId, purchasedOn, items, Status.ACTIVE, now, now);
    }

    /**
     * Replaces the items and the date.
     *
     * @param newDate the corrected day
     * @param newItems the corrected lines
     * @param now edit time
     * @return the edited purchase
     * @throws IllegalStateException when the purchase was cancelled
     */
    public Purchase edit(LocalDate newDate, List<PurchaseItem> newItems, Instant now) {
        requireActive();
        return new Purchase(id, customerId, newDate, newItems, status, createdAt, now);
    }

    /**
     * Cancels the purchase.
     *
     * @param now cancellation time
     * @return the cancelled purchase
     * @throws IllegalStateException when it was already cancelled
     */
    public Purchase cancel(Instant now) {
        requireActive();
        return new Purchase(id, customerId, purchasedOn, items, Status.CANCELLED, createdAt, now);
    }

    /**
     * Tells whether the purchase still counts.
     *
     * @return {@code true} unless cancelled
     */
    public boolean isActive() {
        return status == Status.ACTIVE;
    }

    /**
     * Stamps the purchase earns.
     *
     * @return the sum of its lines, in hundredths
     */
    public int stamps() {
        return items.stream().mapToInt(PurchaseItem::stamps).sum();
    }

    /**
     * Amount paid.
     *
     * @return the sum of its lines, in cents
     */
    public int total() {
        return items.stream().mapToInt(PurchaseItem::total).sum();
    }

    private void requireActive() {
        if (!isActive()) {
            throw new IllegalStateException("Purchase " + id + " is cancelled");
        }
    }
}
