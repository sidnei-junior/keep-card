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

    /** Validates the fields. */
    public Customer {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(createdAt, "createdAt");
        name = Objects.requireNonNull(name, "name").strip();
        if (name.isEmpty()) {
            throw new IllegalArgumentException("Customer name must not be blank");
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
     * Tells whether the customer has no account yet.
     *
     * @return {@code true} while anonymous
     */
    public boolean isAnonymous() {
        return accountId == null;
    }
}
