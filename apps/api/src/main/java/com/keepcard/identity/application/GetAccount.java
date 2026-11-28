package com.keepcard.identity.application;

import com.keepcard.identity.domain.Account;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

/** Reads the account of the authenticated caller. */
public class GetAccount {

    private final AccountRepository accounts;

    /**
     * Creates the use case.
     *
     * @param accounts account storage
     */
    public GetAccount(AccountRepository accounts) {
        this.accounts = accounts;
    }

    /**
     * Finds an account.
     *
     * @param id account id taken from the token
     * @return the account
     * @throws AccountNotFoundException when it no longer exists
     */
    @Transactional(readOnly = true)
    public Account handle(UUID id) {
        return accounts.findById(id).orElseThrow(() -> new AccountNotFoundException(id));
    }
}
