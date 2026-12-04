package com.keepcard.identity.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.keepcard.identity.AccountRegistered;
import com.keepcard.identity.Role;
import com.keepcard.identity.application.IdentityFakes.FixedTokenIssuer;
import com.keepcard.identity.application.IdentityFakes.InMemoryAccounts;
import com.keepcard.identity.application.IdentityFakes.RecordingEvents;
import com.keepcard.identity.application.IdentityFakes.ReversingHasher;
import java.time.Clock;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SignUpTest {

    private final InMemoryAccounts accounts = new InMemoryAccounts();
    private final RecordingEvents events = new RecordingEvents();
    private final SignUp signUp = new SignUp(
            accounts,
            new ReversingHasher(),
            new FixedTokenIssuer(),
            events,
            Clock.fixed(IdentityFakes.NOW, ZoneOffset.UTC));

    @Test
    void createsCustomerAccountWithHashedPassword() {
        var result = signUp.handle("  Ana  ", "Ana@Example.com ", "secret123", null);

        var account = result.account();
        assertThat(account.name()).isEqualTo("Ana");
        assertThat(account.email()).isEqualTo("ana@example.com");
        assertThat(account.role()).isEqualTo(Role.CUSTOMER);
        assertThat(account.passwordHash()).isEqualTo("321terces");
        assertThat(account.createdAt()).isEqualTo(IdentityFakes.NOW);
        assertThat(accounts.findById(account.id())).contains(account);
        assertThat(result.token().value()).isEqualTo("token-for-ana@example.com");
    }

    @ParameterizedTest
    @CsvSource(
            value = {"NULL, NULL", "'  ', NULL", "(84) 99818-3984, 84998183984"},
            nullValues = "NULL")
    void publishesAccountRegisteredWithThePhoneDigits(String typed, String digits) {
        var account =
                signUp.handle("Ana", "ana@example.com", "secret123", typed).account();

        assertThat(events.registered)
                .containsExactly(new AccountRegistered(account.id(), "Ana", "ana@example.com", digits));
    }

    @ParameterizedTest
    @CsvSource({"ana@example.com", "ANA@example.com", "' ana@example.com '"})
    void rejectsAnEmailThatAlreadyHasAnAccount(String email) {
        signUp.handle("Ana", "ana@example.com", "secret123", null);

        assertThatThrownBy(() -> signUp.handle("Other", email, "secret456", null))
                .isInstanceOf(EmailAlreadyRegisteredException.class);
        assertThat(accounts.size()).isEqualTo(1);
        assertThat(events.registered).hasSize(1);
    }
}
