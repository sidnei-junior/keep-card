package com.keepcard.identity.application;

/**
 * The verified claims of a Google ID token.
 *
 * @param subject Google account id ({@code sub})
 * @param email email of the Google account
 * @param emailVerified whether Google verified the email
 * @param name display name, or the email when Google sends none
 */
public record GoogleIdentity(String subject, String email, boolean emailVerified, String name) {}
