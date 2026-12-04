package com.keepcard.card.application;

import com.keepcard.card.domain.Card;
import com.keepcard.card.domain.Customer;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

final class CardFakes {

    static final Instant NOW = Instant.parse("2026-11-30T12:00:00Z");

    private CardFakes() {}

    static final class InMemoryCustomers implements CustomerRepository {

        final Map<UUID, Customer> byId = new HashMap<>();

        @Override
        public void save(Customer customer) {
            byId.put(customer.id(), customer);
        }

        @Override
        public Optional<Customer> findById(UUID id) {
            return Optional.ofNullable(byId.get(id));
        }
    }

    static final class InMemoryCards implements CardRepository {

        final Map<UUID, Card> byId = new HashMap<>();
        private long lastNumber;

        @Override
        public long nextNumber() {
            return ++lastNumber;
        }

        @Override
        public void save(Card card) {
            byId.put(card.id(), card);
        }

        @Override
        public List<Card> findAll() {
            return byId.values().stream()
                    .sorted(Comparator.comparingLong(Card::number).reversed())
                    .toList();
        }
    }
}
