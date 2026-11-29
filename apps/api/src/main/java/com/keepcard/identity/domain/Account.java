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
 * @param googleSubject Google account id ({@code sub} claim) once linked, or {@code null}
 * @param role what the account may do
 * @param createdAt creation time
 */
public record Account(
        UUID id,
        String name,
        String email,
        @Nullable String passwordHash,
        @Nullable String googleSubject,
        Role role,
        Instant createdAt) {

    /** Validates and normalizes the fields. */
    public Account {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(role, "role");
        Objects.requireNonNull(createdAt, "createdAt");
        name = Objects.requireNonNull(name, "name").strip();
        email = normalizeEmail(email);
    }

    /**
     * Creates a new account with a random id and no Google link.
     *
     * @param name display name
     * @param email email, normalized on creation
     * @param passwordHash password hash, or {@code null}
     * @param role role of the account
     * @param now creation time
     * @return the new account
     */
    public static Account create(String name, String email, @Nullable String passwordHash, Role role, Instant now) {
        return new Account(UUID.randomUUID(), name, email, passwordHash, null, role, now);
    }

    /**
     * Creates a customer account that signs in with Google only.
     *
     * @param name name from the Google profile
     * @param email verified Google email
     * @param googleSubject Google account id
     * @param now creation time
     * @return the new account
     */
    public static Account createWithGoogle(String name, String email, String googleSubject, Instant now) {
        return new Account(UUID.randomUUID(), name, email, null, googleSubject, Role.CUSTOMER, now);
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

    /**
     * Links a Google account, so later Google sign-ins find this account by its subject.
     *
     * @param subject Google account id
     * @return the linked account
     */
    public Account linkGoogle(String subject) {
        return new Account(id, name, email, passwordHash, subject, role, createdAt);
    }
}
