package com.keepcard.card.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CustomerTest {

    private static final Instant NOW = Instant.parse("2026-11-28T12:00:00Z");

    @Test
    void accountCustomerReusesTheAccountIdAndIsLinked() {
        var accountId = UUID.randomUUID();

        var customer = Customer.forAccount(accountId, " Ana ", NOW);

        assertThat(customer.id()).isEqualTo(accountId);
        assertThat(customer.accountId()).isEqualTo(accountId);
        assertThat(customer.linkedAt()).isEqualTo(NOW);
        assertThat(customer.name()).isEqualTo("Ana");
        assertThat(customer.isAnonymous()).isFalse();
    }

    @Test
    void customerWithoutAccountIsAnonymous() {
        assertThat(new Customer(UUID.randomUUID(), "Bia", null, null, NOW).isAnonymous())
                .isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void rejectsBlankNames(String name) {
        assertThatThrownBy(() -> new Customer(UUID.randomUUID(), name, null, null, NOW))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void requiresAccountAndLinkTimeTogether() {
        assertThatThrownBy(() -> new Customer(UUID.randomUUID(), "Ana", UUID.randomUUID(), null, NOW))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Customer(UUID.randomUUID(), "Ana", null, NOW, NOW))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
