package com.keepcard.identity.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.keepcard.identity.Role;
import com.keepcard.identity.application.IdentityFakes.FixedTokenIssuer;
import com.keepcard.identity.application.IdentityFakes.InMemoryAccounts;
import com.keepcard.identity.application.IdentityFakes.ReversingHasher;
import com.keepcard.identity.domain.Account;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class LogInTest {

    private final InMemoryAccounts accounts = new InMemoryAccounts();
    private final ReversingHasher hasher = new ReversingHasher();
    private final LogIn logIn = new LogIn(accounts, hasher, new FixedTokenIssuer());

    @BeforeEach
    void createAccounts() {
        accounts.save(
                Account.create("Ana", "ana@example.com", hasher.hash("secret123"), Role.CUSTOMER, IdentityFakes.NOW));
        accounts.save(Account.create("Google only", "google@example.com", null, Role.CUSTOMER, IdentityFakes.NOW));
    }

    @Test
    void issuesTokenForValidCredentials() {
        var result = logIn.handle(" ANA@example.com", "secret123");

        assertThat(result.account().email()).isEqualTo("ana@example.com");
        assertThat(result.token().value()).isEqualTo("token-for-ana@example.com");
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({
        "wrong password, ana@example.com, wrong-password",
        "unknown email, nobody@example.com, secret123",
        "account without password, google@example.com, secret123"
    })
    void rejectsInvalidCredentials(String scenario, String email, String password) {
        assertThatThrownBy(() -> logIn.handle(email, password)).isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void getAccountFailsForUnknownId() {
        var getAccount = new GetAccount(accounts);

        assertThatThrownBy(() -> getAccount.handle(UUID.randomUUID())).isInstanceOf(AccountNotFoundException.class);
    }
}
