package com.keepcard.identity.application;

import com.keepcard.identity.Role;
import com.keepcard.identity.domain.Account;
import java.time.Clock;
import org.springframework.transaction.annotation.Transactional;

/** Creates the first admin account when it does not exist yet; running it again changes nothing. */
public class EnsureAdmin {

    /** Display name given to the bootstrapped admin. */
    public static final String ADMIN_NAME = "Admin";

    private final AccountRepository accounts;
    private final PasswordHasher passwordHasher;
    private final Clock clock;

    /**
     * Creates the use case.
     *
     * @param accounts account storage
     * @param passwordHasher password hashing
     * @param clock time source
     */
    public EnsureAdmin(AccountRepository accounts, PasswordHasher passwordHasher, Clock clock) {
        this.accounts = accounts;
        this.passwordHasher = passwordHasher;
        this.clock = clock;
    }

    /**
     * Makes sure an admin account exists for the email.
     *
     * @param email admin email
     * @param password admin password, used only when the account is created
     * @return what happened
     */
    @Transactional
    public Outcome handle(String email, String password) {
        var existing = accounts.findByEmail(Account.normalizeEmail(email));
        if (existing.isPresent()) {
            return existing.get().role() == Role.ADMIN ? Outcome.ALREADY_ADMIN : Outcome.EMAIL_TAKEN_BY_CUSTOMER;
        }
        accounts.save(Account.create(ADMIN_NAME, email, passwordHasher.hash(password), Role.ADMIN, clock.instant()));
        return Outcome.CREATED;
    }

    /** Result of {@link #handle}. */
    public enum Outcome {
        /** A new admin account was created. */
        CREATED,
        /** The admin account already existed. */
        ALREADY_ADMIN,
        /** A customer account uses the email, so no admin was created. */
        EMAIL_TAKEN_BY_CUSTOMER
    }
}
