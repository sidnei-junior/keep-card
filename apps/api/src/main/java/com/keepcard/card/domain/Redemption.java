package com.keepcard.card.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * A reward an admin handed to a customer linked to an account, paid with stamps. The stamps may come from several
 * customers of the same account; {@link #parts()} says how much each one paid. A redemption is never deleted: a
 * cancellation keeps it as {@link Status#CANCELLED} and gives the stamps back.
 *
 * @param id redemption id
 * @param customerId the customer the admin chose, linked to an account
 * @param productId the reward product
 * @param productName the product's name when redeemed
 * @param cost stamps paid, in hundredths
 * @param productionCost what the reward cost the store to make, in cents, copied from the product when redeemed
 * @param parts stamps taken from each customer, adding up to the cost
 * @param status whether it still counts
 * @param createdAt when it was redeemed
 * @param updatedAt last change
 */
public record Redemption(
        UUID id,
        UUID customerId,
        UUID productId,
        String productName,
        int cost,
        int productionCost,
        List<Part> parts,
        Status status,
        Instant createdAt,
        Instant updatedAt) {

    /** Whether a redemption still counts. */
    public enum Status {
        /** The stamps are spent. */
        ACTIVE,
        /** Cancelled by an admin; kept for history, its stamps given back. */
        CANCELLED
    }

    /**
     * Stamps one customer paid.
     *
     * @param customerId the customer whose cards gave the stamps
     * @param amount stamps in hundredths, positive
     */
    public record Part(UUID customerId, int amount) {

        /** Validates the fields. */
        public Part {
            Objects.requireNonNull(customerId, "customerId");
            if (amount <= 0) {
                throw new IllegalArgumentException("A part must take stamps");
            }
        }
    }

    /**
     * Stamps a customer can still spend.
     *
     * @param customerId the customer
     * @param available stamps in hundredths
     */
    public record Balance(UUID customerId, int available) {}

    /** Validates the fields. */
    public Redemption {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(customerId, "customerId");
        Objects.requireNonNull(productId, "productId");
        Objects.requireNonNull(productName, "productName");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
        parts = List.copyOf(parts);
        if (cost <= 0) {
            throw new IllegalArgumentException("A reward costs stamps");
        }
        if (productionCost < 0) {
            throw new IllegalArgumentException("A production cost cannot be negative");
        }
        if (parts.stream().mapToInt(Part::amount).sum() != cost) {
            throw new IllegalArgumentException("The parts must add up to the cost");
        }
        var payers = new HashSet<UUID>();
        for (var part : parts) {
            if (!payers.add(part.customerId())) {
                throw new IllegalArgumentException("Each customer pays once per redemption: " + part.customerId());
            }
        }
    }

    /**
     * Redeems a reward, taking the stamps from the balances in the order given, so the oldest cards pay first.
     *
     * @param customerId the customer the admin chose
     * @param productId the reward product
     * @param productName the product's current name
     * @param cost stamps needed, in hundredths
     * @param productionCost the product's current production cost, in cents
     * @param balances what each customer of the account can spend, oldest cards first
     * @param now redemption time
     * @return the active redemption
     * @throws InsufficientStampsException when the balances do not cover the cost
     */
    public static Redemption redeem(
            UUID customerId,
            UUID productId,
            String productName,
            int cost,
            int productionCost,
            List<Balance> balances,
            Instant now) {
        var available = balances.stream()
                .mapToInt(balance -> Math.max(balance.available(), 0))
                .sum();
        if (available < cost) {
            throw new InsufficientStampsException(cost, available);
        }
        var parts = new ArrayList<Part>();
        var left = cost;
        for (var balance : balances) {
            var taken = Math.min(left, Math.max(balance.available(), 0));
            if (taken > 0) {
                parts.add(new Part(balance.customerId(), taken));
                left -= taken;
            }
        }
        return new Redemption(
                UUID.randomUUID(),
                customerId,
                productId,
                productName,
                cost,
                productionCost,
                parts,
                Status.ACTIVE,
                now,
                now);
    }

    /**
     * Cancels the redemption, giving the stamps back.
     *
     * @param now cancellation time
     * @return the cancelled redemption
     * @throws IllegalStateException when it was already cancelled
     */
    public Redemption cancel(Instant now) {
        if (!isActive()) {
            throw new IllegalStateException("Redemption " + id + " is cancelled");
        }
        return new Redemption(
                id, customerId, productId, productName, cost, productionCost, parts, Status.CANCELLED, createdAt, now);
    }

    /**
     * Tells whether the stamps are still spent.
     *
     * @return {@code true} unless cancelled
     */
    public boolean isActive() {
        return status == Status.ACTIVE;
    }
}
