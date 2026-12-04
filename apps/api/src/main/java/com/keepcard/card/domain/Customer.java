package com.keepcard.card.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * A person the store knows. Without an account the customer is <em>anonymous</em>; once linked, {@code accountId}
 * and {@code linkedAt} are set and never cleared, keeping the history.
 *
 * @param id customer id
 * @param name name given at sign-up or by the admin
 * @param accountId linked account, or {@code null} while anonymous
 * @param linkedAt when the account was linked, or {@code null} while anonymous
 * @param createdAt creation time
 */
public record Customer(
        UUID id,
        String name,
        @Nullable UUID accountId,
        @Nullable Instant linkedAt,
        Instant createdAt) {

    /** Longest name accepted, the same limit as account names. */
    public static final int MAX_NAME_LENGTH = 120;

    /** Validates the fields. */
    public Customer {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(createdAt, "createdAt");
        name = Objects.requireNonNull(name, "name").strip();
        if (name.isEmpty() || name.length() > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException("Customer name must have 1 to " + MAX_NAME_LENGTH + " characters");
        }
        if ((accountId == null) != (linkedAt == null)) {
            throw new IllegalArgumentException("accountId and linkedAt must be set together");
        }
    }

    /**
     * The customer created for a new account. It reuses the account id as its own id, so handling the same
     * sign-up twice finds the existing customer instead of creating another one.
     *
     * @param accountId the new account
     * @param name name given at sign-up
     * @param now creation time
     * @return the customer, already linked
     */
    public static Customer forAccount(UUID accountId, String name, Instant now) {
        return new Customer(accountId, name, accountId, now, now);
    }

    /**
     * A customer the admin registers by name when issuing a card, before the person has an account.
     *
     * @param name name given by the admin
     * @param now creation time
     * @return the anonymous customer
     */
    public static Customer anonymous(String name, Instant now) {
        return new Customer(UUID.randomUUID(), name, null, null, now);
    }

    /**
     * Links an anonymous customer to an account. Links are final, so a customer that already has an account cannot
     * be linked again.
     *
     * @param account the account
     * @param now link time
     * @return the linked customer, keeping its id, name and cards
     * @throws IllegalStateException when the customer already has an account
     */
    public Customer linkTo(UUID account, Instant now) {
        if (!isAnonymous()) {
            throw new IllegalStateException("Customer " + id + " is already linked to an account");
        }
        return new Customer(id, name, Objects.requireNonNull(account, "account"), now, createdAt);
    }

    /**
     * Tells whether the customer has no account yet.
     *
     * @return {@code true} while anonymous
     */
    public boolean isAnonymous() {
        return accountId == null;
    }
}
