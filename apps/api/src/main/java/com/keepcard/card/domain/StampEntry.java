package com.keepcard.card.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * One change in a customer's stamps. Entries are only appended, never changed, so the balance can always be
 * explained.
 *
 * @param id entry id
 * @param customerId whose stamps changed
 * @param purchaseId the purchase behind the change
 * @param kind credit or reversal
 * @param amount stamps in hundredths: positive for credits, negative for reversals
 * @param createdAt when it was recorded
 */
public record StampEntry(UUID id, UUID customerId, UUID purchaseId, Kind kind, int amount, Instant createdAt) {

    /** Why the stamps changed. */
    public enum Kind {
        /** A purchase earned stamps. */
        CREDIT,
        /** An edit or cancellation took back stamps credited before. */
        REVERSAL
    }

    /** Validates the fields. */
    public StampEntry {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(customerId, "customerId");
        Objects.requireNonNull(purchaseId, "purchaseId");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(createdAt, "createdAt");
        if (kind == Kind.CREDIT ? amount < 0 : amount > 0) {
            throw new IllegalArgumentException("Credits are positive and reversals negative");
        }
    }

    /**
     * Credits the stamps of a purchase.
     *
     * @param purchase the purchase
     * @param now record time
     * @return the credit
     */
    public static StampEntry credit(Purchase purchase, Instant now) {
        return new StampEntry(
                UUID.randomUUID(), purchase.customerId(), purchase.id(), Kind.CREDIT, purchase.stamps(), now);
    }

    /**
     * Takes back the stamps a purchase had earned.
     *
     * @param purchase the purchase as it was before the change
     * @param now record time
     * @return the reversal
     */
    public static StampEntry reversal(Purchase purchase, Instant now) {
        return new StampEntry(
                UUID.randomUUID(), purchase.customerId(), purchase.id(), Kind.REVERSAL, -purchase.stamps(), now);
    }
}
