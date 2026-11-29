package com.keepcard.identity.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.keepcard.identity.Role;
import com.keepcard.identity.application.EnsureAdmin.Outcome;
import com.keepcard.identity.application.IdentityFakes.InMemoryAccounts;
import com.keepcard.identity.application.IdentityFakes.ReversingHasher;
import com.keepcard.identity.domain.Account;
import java.time.Clock;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class EnsureAdminTest {

    private final InMemoryAccounts accounts = new InMemoryAccounts();
    private final EnsureAdmin ensureAdmin =
            new EnsureAdmin(accounts, new ReversingHasher(), Clock.fixed(IdentityFakes.NOW, ZoneOffset.UTC));

    @Test
    void createsTheAdminOnce() {
        assertThat(ensureAdmin.handle("Admin@Store.com", "admin-secret")).isEqualTo(Outcome.CREATED);
        assertThat(ensureAdmin.handle("admin@store.com", "other-secret")).isEqualTo(Outcome.ALREADY_ADMIN);

        var admin = accounts.findByEmail("admin@store.com").orElseThrow();
        assertThat(admin.role()).isEqualTo(Role.ADMIN);
        assertThat(admin.name()).isEqualTo(EnsureAdmin.ADMIN_NAME);
        assertThat(admin.passwordHash()).isEqualTo("terces-nimda");
        assertThat(accounts.size()).isEqualTo(1);
    }

    @Test
    void doesNotPromoteACustomer() {
        accounts.save(Account.create("Ana", "ana@example.com", "hash", Role.CUSTOMER, IdentityFakes.NOW));

        assertThat(ensureAdmin.handle("ana@example.com", "admin-secret")).isEqualTo(Outcome.EMAIL_TAKEN_BY_CUSTOMER);
        assertThat(accounts.findByEmail("ana@example.com").orElseThrow().role()).isEqualTo(Role.CUSTOMER);
    }
}
