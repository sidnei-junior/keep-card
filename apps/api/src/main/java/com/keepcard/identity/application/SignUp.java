package com.keepcard.identity.application;

import com.keepcard.identity.AccountRegistered;
import com.keepcard.identity.Role;
import com.keepcard.identity.domain.Account;
import java.time.Clock;
import org.springframework.transaction.annotation.Transactional;

/** Creates a customer account with email and password and logs it in. */
public class SignUp {

    private final AccountRepository accounts;
    private final PasswordHasher passwordHasher;
    private final TokenIssuer tokenIssuer;
    private final AccountEvents events;
    private final Clock clock;

    /**
     * Creates the use case.
     *
     * @param accounts account storage
     * @param passwordHasher password hashing
     * @param tokenIssuer access tokens
     * @param events event publishing
     * @param clock time source
     */
    public SignUp(
            AccountRepository accounts,
            PasswordHasher passwordHasher,
            TokenIssuer tokenIssuer,
            AccountEvents events,
            Clock clock) {
        this.accounts = accounts;
        this.passwordHasher = passwordHasher;
        this.tokenIssuer = tokenIssuer;
        this.events = events;
        this.clock = clock;
    }

    /**
     * Signs up a customer.
     *
     * @param name display name
     * @param email email, compared case-insensitively
     * @param password raw password
     * @return the new account and its token
     * @throws EmailAlreadyRegisteredException when the email already has an account
     */
    @Transactional
    public Authentication handle(String name, String email, String password) {
        var normalizedEmail = Account.normalizeEmail(email);
        if (accounts.findByEmail(normalizedEmail).isPresent()) {
            throw new EmailAlreadyRegisteredException(normalizedEmail);
        }
        var account =
                Account.create(name, normalizedEmail, passwordHasher.hash(password), Role.CUSTOMER, clock.instant());
        accounts.save(account);
        events.registered(new AccountRegistered(account.id(), account.name(), account.email()));
        return new Authentication(account, tokenIssuer.issue(account));
    }
}
