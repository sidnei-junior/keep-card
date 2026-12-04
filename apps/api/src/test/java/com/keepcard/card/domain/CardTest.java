package com.keepcard.card.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CardTest {

    private static final Instant NOW = Instant.parse("2026-11-30T12:00:00Z");

    @Test
    void issuesToTheCustomer() {
        var customer = Customer.anonymous("Bia", NOW);

        var card = Card.issue(42, customer, NOW);

        assertThat(card.number()).isEqualTo(42);
        assertThat(card.customerId()).isEqualTo(customer.id());
        assertThat(card.issuedAt()).isEqualTo(NOW);
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -1})
    void rejectsNumbersBelowOne(long number) {
        var customer = Customer.anonymous("Bia", NOW);

        assertThatThrownBy(() -> Card.issue(number, customer, NOW)).isInstanceOf(IllegalArgumentException.class);
    }
}
