package com.keepcard.identity.application;

import com.keepcard.identity.AccountRegistered;
import com.keepcard.identity.domain.Account;
import java.time.Clock;
import org.springframework.transaction.annotation.Transactional;

/**
 * Signs in with a Google ID token. The account is found by its Google subject, then by email (linking Google to an
 * existing password account, since Google verified the email), and otherwise created as a new customer.
 */
public class SignInWithGoogle {

    private final GoogleTokenVerifier verifier;
    private final AccountRepository accounts;
    private final TokenIssuer tokenIssuer;
    private final AccountEvents events;
    private final Clock clock;

    /**
     * Creates the use case.
     *
     * @param verifier Google token verification
     * @param accounts account storage
     * @param tokenIssuer access tokens
     * @param events event publishing
     * @param clock time source
     */
    public SignInWithGoogle(
            GoogleTokenVerifier verifier,
            AccountRepository accounts,
            TokenIssuer tokenIssuer,
            AccountEvents events,
            Clock clock) {
        this.verifier = verifier;
        this.accounts = accounts;
        this.tokenIssuer = tokenIssuer;
        this.events = events;
        this.clock = clock;
    }

    /**
     * Signs in or signs up with Google.
     *
     * @param idToken Google ID token from the app
     * @return the account and its token
     * @throws GoogleSignInDisabledException when no client id is configured
     * @throws InvalidGoogleTokenException when the token is invalid or its email is not verified
     */
    @Transactional
    public Authentication handle(String idToken) {
        if (!verifier.isEnabled()) {
            throw new GoogleSignInDisabledException();
        }
        var identity = verifier.verify(idToken);
        if (!identity.emailVerified()) {
            throw new InvalidGoogleTokenException("Google email is not verified");
        }
        var account = accounts.findByGoogleSubject(identity.subject())
                .or(() -> accounts.findByEmail(Account.normalizeEmail(identity.email()))
                        .map(existing -> link(existing, identity.subject())))
                .orElseGet(() -> register(identity));
        return new Authentication(account, tokenIssuer.issue(account));
    }

    private Account link(Account account, String subject) {
        var linked = account.linkGoogle(subject);
        accounts.save(linked);
        return linked;
    }

    private Account register(GoogleIdentity identity) {
        var account = Account.createWithGoogle(identity.name(), identity.email(), identity.subject(), clock.instant());
        accounts.save(account);
        events.registered(new AccountRegistered(account.id(), account.name(), account.email(), null));
        return account;
    }
}
