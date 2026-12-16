package com.keepcard.catalog.domain;

import com.keepcard.catalog.ProductColor;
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

    /** Hundredths in one stamp; products only earn and cost whole stamps. */
    public static final int HUNDREDTHS_PER_STAMP = 100;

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
     * Tells whether an amount has no fraction of a stamp.
     *
     * @param hundredths stamps in hundredths
     * @return {@code true} for whole stamps, zero included
     */
    public static boolean isWholeStamps(int hundredths) {
        return hundredths % HUNDREDTHS_PER_STAMP == 0;
    }

    /**
     * The fields the admin edits.
     *
     * @param name display name, unique ignoring case
     * @param price price in cents
     * @param stampValue whole stamps earned per unit, in hundredths ({@code 100} = 1 stamp); {@code 0} earns none
     * @param rewardCost whole stamps needed to redeem it, in hundredths, or {@code null} when it is not a reward
     * @param active whether it can be sold and redeemed
     * @param color label color in the admin
     * @param productionCost cost to make one unit, in cents
     */
    public record Details(
            String name,
            int price,
            int stampValue,
            @Nullable Integer rewardCost,
            boolean active,
            ProductColor color,
            int productionCost) {

        /** Validates and normalizes the fields. */
        public Details {
            name = Objects.requireNonNull(name, "name").strip();
            Objects.requireNonNull(color, "color");
            if (name.isEmpty() || name.length() > MAX_NAME_LENGTH) {
                throw new IllegalArgumentException("Product name must have 1 to " + MAX_NAME_LENGTH + " characters");
            }
            if (price < 0) {
                throw new IllegalArgumentException("Product price must not be negative");
            }
            if (productionCost < 0) {
                throw new IllegalArgumentException("Product production cost must not be negative");
            }
            if (stampValue < 0) {
                throw new IllegalArgumentException("Product stamp value must not be negative");
            }
            if (rewardCost != null && rewardCost <= 0) {
                throw new IllegalArgumentException("Reward cost must be positive");
            }
            if (!isWholeStamps(stampValue) || (rewardCost != null && !isWholeStamps(rewardCost))) {
                throw new IllegalArgumentException("Product stamps must be whole");
            }
        }
    }
}
