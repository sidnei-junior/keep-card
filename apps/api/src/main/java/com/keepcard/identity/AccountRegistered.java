package com.keepcard.identity;

import java.util.UUID;

/**
 * Published when a customer account is created, so other modules can set up what belongs to it.
 *
 * @param accountId id of the new account
 * @param name name given at sign-up
 * @param email normalized email of the account
 */
public record AccountRegistered(UUID accountId, String name, String email) {}
