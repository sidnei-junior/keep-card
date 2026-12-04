package com.keepcard.card.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.keepcard.card.application.CardFakes.InMemoryCustomers;
import java.time.Clock;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CreateAccountCustomerTest {

    private final InMemoryCustomers customers = new InMemoryCustomers();
    private final CreateAccountCustomer createAccountCustomer =
            new CreateAccountCustomer(customers, Clock.fixed(CardFakes.NOW, ZoneOffset.UTC));

    @Test
    void createsTheAccountCustomer() {
        var accountId = UUID.randomUUID();

        var customer = createAccountCustomer.handle(accountId, "Ana", "84998183984");

        assertThat(customers.findById(accountId)).contains(customer);
        assertThat(customer.createdAt()).isEqualTo(CardFakes.NOW);
        assertThat(customer.phone()).isEqualTo("84998183984");
        assertThat(new GetAccountCustomer(customers).handle(accountId)).contains(customer);
    }

    @Test
    void handlingTheSameAccountTwiceKeepsOneCustomer() {
        var accountId = UUID.randomUUID();

        var first = createAccountCustomer.handle(accountId, "Ana", "84998183984");
        var second = createAccountCustomer.handle(accountId, "Ana again", null);

        assertThat(second).isEqualTo(first);
        assertThat(customers.byId).hasSize(1);
    }
}
