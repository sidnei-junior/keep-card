package com.keepcard.identity.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.keepcard.identity.AccountRegistered;
import com.keepcard.identity.Role;
import com.keepcard.identity.application.IdentityFakes.FixedTokenIssuer;
import com.keepcard.identity.application.IdentityFakes.InMemoryAccounts;
import com.keepcard.identity.application.IdentityFakes.RecordingEvents;
import com.keepcard.identity.domain.Account;
import java.time.Clock;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class SignInWithGoogleTest {

    private static final GoogleIdentity ANA = new GoogleIdentity("google-ana", "Ana@Example.com", true, "Ana");

    private final InMemoryAccounts accounts = new InMemoryAccounts();
    private final RecordingEvents events = new RecordingEvents();

    private SignInWithGoogle useCase(boolean enabled, GoogleIdentity identity) {
        GoogleTokenVerifier verifier = new GoogleTokenVerifier() {
            @Override
            public boolean isEnabled() {
                return enabled;
            }

            @Override
            public GoogleIdentity verify(String idToken) {
                if (!"valid-token".equals(idToken)) {
                    throw new InvalidGoogleTokenException("bad token");
                }
                return identity;
            }
        };
        return new SignInWithGoogle(
                verifier, accounts, new FixedTokenIssuer(), events, Clock.fixed(IdentityFakes.NOW, ZoneOffset.UTC));
    }

    @Test
    void createsACustomerOnFirstSignIn() {
        var result = useCase(true, ANA).handle("valid-token");

        var account = result.account();
        assertThat(account.email()).isEqualTo("ana@example.com");
        assertThat(account.googleSubject()).isEqualTo("google-ana");
        assertThat(account.hasPassword()).isFalse();
        assertThat(account.role()).isEqualTo(Role.CUSTOMER);
        assertThat(events.registered)
                .containsExactly(new AccountRegistered(account.id(), "Ana", "ana@example.com", null));
    }

    @Test
    void findsTheSameAccountOnTheNextSignIn() {
        var first = useCase(true, ANA).handle("valid-token").account();

        var second = useCase(true, ANA).handle("valid-token").account();

        assertThat(second.id()).isEqualTo(first.id());
        assertThat(events.registered).hasSize(1);
    }

    @Test
    void linksGoogleToAnExistingPasswordAccount() {
        var existing = Account.create("Ana", "ana@example.com", "hash", Role.CUSTOMER, IdentityFakes.NOW);
        accounts.save(existing);

        var account = useCase(true, ANA).handle("valid-token").account();

        assertThat(account.id()).isEqualTo(existing.id());
        assertThat(account.passwordHash()).isEqualTo("hash");
        assertThat(accounts.findByGoogleSubject("google-ana")).contains(account);
        assertThat(events.registered).isEmpty();
    }

    @Test
    void rejectsUnverifiedEmails() {
        var unverified = new GoogleIdentity("google-x", "x@example.com", false, "X");

        assertThatThrownBy(() -> useCase(true, unverified).handle("valid-token"))
                .isInstanceOf(InvalidGoogleTokenException.class);
        assertThat(accounts.size()).isZero();
    }

    @Test
    void rejectsInvalidTokens() {
        assertThatThrownBy(() -> useCase(true, ANA).handle("forged")).isInstanceOf(InvalidGoogleTokenException.class);
    }

    @Test
    void failsWhenGoogleIsNotConfigured() {
        assertThatThrownBy(() -> useCase(false, ANA).handle("valid-token"))
                .isInstanceOf(GoogleSignInDisabledException.class);
    }
}
