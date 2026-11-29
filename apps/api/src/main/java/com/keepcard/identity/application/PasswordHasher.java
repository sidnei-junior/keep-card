package com.keepcard.identity.application;

/** Hashes and checks passwords. */
public interface PasswordHasher {

    /**
     * Hashes a raw password.
     *
     * @param rawPassword the password typed by the user
     * @return the hash to store
     */
    String hash(String rawPassword);

    /**
     * Checks a raw password against a stored hash.
     *
     * @param rawPassword the password typed by the user
     * @param hash the stored hash
     * @return {@code true} when they match
     */
    boolean matches(String rawPassword, String hash);
}
