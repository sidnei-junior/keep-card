package com.keepcard.identity.application;

import com.keepcard.identity.domain.Account;

/**
 * Result of a successful sign-up or login.
 *
 * @param account the authenticated account
 * @param token its access token
 */
public record Authentication(Account account, IssuedToken token) {}
