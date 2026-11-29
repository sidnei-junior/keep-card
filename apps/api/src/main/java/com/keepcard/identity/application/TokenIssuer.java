package com.keepcard.identity.application;

import com.keepcard.identity.domain.Account;

/** Issues access tokens for authenticated accounts. */
public interface TokenIssuer {

    /**
     * Issues an access token for an account.
     *
     * @param account the authenticated account
     * @return the token and its expiry
     */
    IssuedToken issue(Account account);
}
