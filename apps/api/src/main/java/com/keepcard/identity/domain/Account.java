package com.keepcard.identity.domain;

import com.keepcard.identity.Role;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * A login to keep-card. Email addresses are stored trimmed and lower-cased, so they compare case-insensitively.
 *
 * @param id account id
 * @param name display name
 * @param email normalized email
 * @param passwordHash password hash, or {@code null} for accounts that only sign in with Google
 * @param role what the account may do
 * @param createdAt creation time
 */
public record Account(
        UUID id, String name, String email, @Nullable String passwordHash, Role role, Instant createdAt) {

    /** Validates and normalizes the fields. */
    public Account {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(role, "role");
        Objects.requireNonNull(createdAt, "createdAt");
        name = Objects.requireNonNull(name, "name").strip();
        email = normalizeEmail(email);
    }

    /**
     * Creates a new account with a random id.
     *
     * @param name display name
     * @param email email, normalized on creation
     * @param passwordHash password hash, or {@code null}
     * @param role role of the account
     * @param now creation time
     * @return the new account
     */
    public static Account create(String name, String email, @Nullable String passwordHash, Role role, Instant now) {
        return new Account(UUID.randomUUID(), name, email, passwordHash, role, now);
    }

    /**
     * Normalizes an email address for storage and lookups.
     *
     * @param email raw email
     * @return the email trimmed and lower-cased
     */
    public static String normalizeEmail(String email) {
        return Objects.requireNonNull(email, "email").strip().toLowerCase(Locale.ROOT);
    }

    /**
     * Tells whether the account can log in with a password.
     *
     * @return {@code true} when a password hash is set
     */
    public boolean hasPassword() {
        return passwordHash != null;
    }
}
