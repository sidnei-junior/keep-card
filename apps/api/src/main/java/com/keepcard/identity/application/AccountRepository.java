package com.keepcard.identity.application;

import com.keepcard.identity.domain.Account;
import java.util.Optional;
import java.util.UUID;

/** Stores accounts. */
public interface AccountRepository {

    /**
     * Saves a new or changed account.
     *
     * @param account the account
     */
    void save(Account account);

    /**
     * Finds an account by its normalized email.
     *
     * @param email normalized email
     * @return the account, if any
     */
    Optional<Account> findByEmail(String email);

    /**
     * Finds an account by id.
     *
     * @param id account id
     * @return the account, if any
     */
    Optional<Account> findById(UUID id);

    /**
     * Finds the account linked to a Google account.
     *
     * @param googleSubject Google account id
     * @return the account, if any
     */
    Optional<Account> findByGoogleSubject(String googleSubject);
}
