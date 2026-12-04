package com.keepcard.card.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * A loyalty card handed to a customer. Numbers come from a database sequence, so they are unique and only grow; the
 * apps show them zero-padded, e.g. {@code #00042}.
 *
 * @param id card id
 * @param number sequential number, starting at 1
 * @param customerId owning customer
 * @param issuedAt when the admin issued it
 */
public record Card(UUID id, long number, UUID customerId, Instant issuedAt) {

    /** Stamps that fill a card; a purchase that goes past it continues on a new card. */
    public static final int STAMP_CAPACITY = 10;

    /** Validates the fields. */
    public Card {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(customerId, "customerId");
        Objects.requireNonNull(issuedAt, "issuedAt");
        if (number < 1) {
            throw new IllegalArgumentException("Card number must be positive");
        }
    }

    /**
     * Issues a new card with a random id.
     *
     * @param number the next sequence number
     * @param customer the owner
     * @param now issue time
     * @return the card
     */
    public static Card issue(long number, Customer customer, Instant now) {
        return new Card(UUID.randomUUID(), number, customer.id(), now);
    }
}
