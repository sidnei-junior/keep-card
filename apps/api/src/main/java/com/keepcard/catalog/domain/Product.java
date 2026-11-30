package com.keepcard.catalog.domain;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Something the store sells. Products are never deleted, only deactivated, because purchases keep pointing to them;
 * a product with a {@code rewardCost} can also be redeemed as a reward.
 *
 * @param id product id
 * @param details what the admin edits
 * @param createdAt creation time
 * @param updatedAt last change time
 */
public record Product(UUID id, Details details, Instant createdAt, Instant updatedAt) {

    /** Longest name accepted. */
    public static final int MAX_NAME_LENGTH = 120;

    /** Validates the fields. */
    public Product {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(details, "details");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
    }

    /**
     * Creates a new product with a random id.
     *
     * @param details what the admin entered
     * @param now creation time
     * @return the new product
     */
    public static Product create(Details details, Instant now) {
        return new Product(UUID.randomUUID(), details, now, now);
    }

    /**
     * Replaces what the admin edits, keeping the id and creation time.
     *
     * @param newDetails the new values
     * @param now change time
     * @return the changed product
     */
    public Product update(Details newDetails, Instant now) {
        return new Product(id, newDetails, createdAt, now);
    }

    /**
     * Tells whether customers can redeem this product as a reward.
     *
     * @return {@code true} when it is active and has a reward cost
     */
    public boolean isRedeemable() {
        return details.active() && details.rewardCost() != null;
    }

    /**
     * Key that keeps names unique regardless of case and surrounding spaces.
     *
     * @param name a product name
     * @return the name trimmed and lower-cased
     */
    public static String nameKey(String name) {
        return name.strip().toLowerCase(Locale.ROOT);
    }

    /**
     * The fields the admin edits.
     *
     * @param name display name, unique ignoring case
     * @param price price in cents
     * @param stampValue stamps earned per unit, in hundredths of a stamp ({@code 70} = 0.7); {@code 0} earns none
     * @param rewardCost stamps needed to redeem it, in hundredths of a stamp, or {@code null} when it is not a reward
     * @param active whether it can be sold and redeemed
     */
    public record Details(
            String name,
            int price,
            int stampValue,
            @Nullable Integer rewardCost,
            boolean active) {

        /** Validates and normalizes the fields. */
        public Details {
            name = Objects.requireNonNull(name, "name").strip();
            if (name.isEmpty() || name.length() > MAX_NAME_LENGTH) {
                throw new IllegalArgumentException("Product name must have 1 to " + MAX_NAME_LENGTH + " characters");
            }
            if (price < 0) {
                throw new IllegalArgumentException("Product price must not be negative");
            }
            if (stampValue < 0) {
                throw new IllegalArgumentException("Product stamp value must not be negative");
            }
            if (rewardCost != null && rewardCost <= 0) {
                throw new IllegalArgumentException("Reward cost must be positive");
            }
        }
    }
}
