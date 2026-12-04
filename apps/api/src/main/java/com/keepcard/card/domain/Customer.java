package com.keepcard.card.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;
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
 * @param phone phone digits with area code (and optionally the country code), or {@code null} when not given
 */
public record Customer(
        UUID id,
        String name,
        @Nullable UUID accountId,
        @Nullable Instant linkedAt,
        Instant createdAt,
        @Nullable String phone) {

    /** Longest name accepted, the same limit as account names. */
    public static final int MAX_NAME_LENGTH = 120;

    /**
     * Phone as typed by a person: 10 to 13 digits, with any separators between them, such as
     * {@code (84) 99818-3984} or {@code +55 84 99818 3984}.
     */
    public static final String PHONE_INPUT_PATTERN = "^\\D*(\\d\\D*){10,13}$";

    private static final Pattern PHONE_DIGITS = Pattern.compile("\\d{10,13}");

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
        if (phone != null && !PHONE_DIGITS.matcher(phone).matches()) {
            throw new IllegalArgumentException("Customer phone must have 10 to 13 digits only");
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
        return new Customer(accountId, name, accountId, now, now, null);
    }

    /**
     * A customer the admin registers by name when issuing a card, before the person has an account.
     *
     * @param name name given by the admin
     * @param now creation time
     * @return the anonymous customer
     */
    public static Customer anonymous(String name, Instant now) {
        return new Customer(UUID.randomUUID(), name, null, null, now, null);
    }

    /**
     * Keeps only the digits of a phone as typed, so searches can match any part of it.
     *
     * @param typed the phone as typed, or {@code null}
     * @return the digits, or {@code null} when nothing was typed
     */
    public static @Nullable String phoneDigits(@Nullable String typed) {
        if (typed == null || typed.isBlank()) {
            return null;
        }
        return typed.replaceAll("\\D", "");
    }

    /**
     * Sets the phone.
     *
     * @param typed the phone as typed, or {@code null} to clear it
     * @return the customer with the phone
     * @throws IllegalArgumentException when the phone does not have 10 to 13 digits
     */
    public Customer withPhone(@Nullable String typed) {
        return new Customer(id, name, accountId, linkedAt, createdAt, phoneDigits(typed));
    }

    /**
     * Links an anonymous customer to an account. Links are final, so a customer that already has an account cannot
     * be linked again.
     *
     * @param account the account
     * @param now link time
     * @return the linked customer, keeping its id, name, phone and cards
     * @throws IllegalStateException when the customer already has an account
     */
    public Customer linkTo(UUID account, Instant now) {
        if (!isAnonymous()) {
            throw new IllegalStateException("Customer " + id + " is already linked to an account");
        }
        return new Customer(id, name, Objects.requireNonNull(account, "account"), now, createdAt, phone);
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
