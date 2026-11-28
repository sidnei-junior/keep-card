package com.keepcard.identity.application;

import com.keepcard.identity.domain.Account;
import org.springframework.transaction.annotation.Transactional;

/** Logs an account in with email and password. */
public class LogIn {

    private final AccountRepository accounts;
    private final PasswordHasher passwordHasher;
    private final TokenIssuer tokenIssuer;

    /**
     * Creates the use case.
     *
     * @param accounts account storage
     * @param passwordHasher password checking
     * @param tokenIssuer access tokens
     */
    public LogIn(AccountRepository accounts, PasswordHasher passwordHasher, TokenIssuer tokenIssuer) {
        this.accounts = accounts;
        this.passwordHasher = passwordHasher;
        this.tokenIssuer = tokenIssuer;
    }

    /**
     * Logs in.
     *
     * @param email email, compared case-insensitively
     * @param password raw password
     * @return the account and its token
     * @throws InvalidCredentialsException when the email is unknown, the account has no password or it does not
     *     match
     */
    @Transactional(readOnly = true)
    public Authentication handle(String email, String password) {
        var account = accounts.findByEmail(Account.normalizeEmail(email))
                .filter(found -> passwordMatches(found, password))
                .orElseThrow(InvalidCredentialsException::new);
        return new Authentication(account, tokenIssuer.issue(account));
    }

    private boolean passwordMatches(Account account, String password) {
        var hash = account.passwordHash();
        return hash != null && passwordHasher.matches(password, hash);
    }
}
