package com.keepcard.card.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.keepcard.card.domain.Customer;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CreateAccountCustomerTest {

    private static final Instant NOW = Instant.parse("2026-11-28T12:00:00Z");

    private final InMemoryCustomers customers = new InMemoryCustomers();
    private final CreateAccountCustomer createAccountCustomer =
            new CreateAccountCustomer(customers, Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void createsTheAccountCustomer() {
        var accountId = UUID.randomUUID();

        var customer = createAccountCustomer.handle(accountId, "Ana");

        assertThat(customers.findById(accountId)).contains(customer);
        assertThat(customer.createdAt()).isEqualTo(NOW);
        assertThat(new GetAccountCustomer(customers).handle(accountId)).contains(customer);
    }

    @Test
    void handlingTheSameAccountTwiceKeepsOneCustomer() {
        var accountId = UUID.randomUUID();

        var first = createAccountCustomer.handle(accountId, "Ana");
        var second = createAccountCustomer.handle(accountId, "Ana again");

        assertThat(second).isEqualTo(first);
        assertThat(customers.byId).hasSize(1);
    }

    private static final class InMemoryCustomers implements CustomerRepository {

        private final Map<UUID, Customer> byId = new HashMap<>();

        @Override
        public void save(Customer customer) {
            byId.put(customer.id(), customer);
        }

        @Override
        public Optional<Customer> findById(UUID id) {
            return Optional.ofNullable(byId.get(id));
        }
    }
}
