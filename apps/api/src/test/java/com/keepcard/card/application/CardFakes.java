package com.keepcard.card.application;

import com.keepcard.card.domain.Card;
import com.keepcard.card.domain.Customer;
import com.keepcard.identity.AccountDirectory;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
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

        @Override
        public List<Customer> findAllById(Collection<UUID> ids) {
            return ids.stream().map(byId::get).filter(Objects::nonNull).toList();
        }

        @Override
        public List<Customer> searchByName(String query, int limit) {
            var needle = query.strip().toLowerCase(Locale.ROOT);
            return byId.values().stream()
                    .filter(customer -> customer.name().toLowerCase(Locale.ROOT).contains(needle))
                    .sorted(Comparator.comparing(customer -> customer.name().toLowerCase(Locale.ROOT)))
                    .limit(limit)
                    .toList();
        }

        @Override
        public List<Customer> searchByPhone(String digits, int limit) {
            return byId.values().stream()
                    .filter(customer -> customer.phone() != null
                            && Objects.requireNonNull(customer.phone()).contains(digits))
                    .limit(limit)
                    .toList();
        }

        @Override
        public List<Customer> findAllByAccountIds(Collection<UUID> accountIds) {
            return byId.values().stream()
                    .filter(customer -> customer.accountId() != null && accountIds.contains(customer.accountId()))
                    .toList();
        }
    }

    static final class InMemoryAccountDirectory implements AccountDirectory {

        final Map<UUID, String> emails = new HashMap<>();
        final List<Collection<UUID>> queries = new ArrayList<>();

        @Override
        public Map<UUID, String> emailsOf(Collection<UUID> accountIds) {
            queries.add(List.copyOf(accountIds));
            var found = new HashMap<UUID, String>();
            accountIds.stream().filter(emails::containsKey).forEach(id -> found.put(id, emails.get(id)));
            return found;
        }

        @Override
        public List<UUID> searchByEmail(String query, int limit) {
            var needle = query.strip().toLowerCase(Locale.ROOT);
            return emails.entrySet().stream()
                    .filter(entry -> entry.getValue().contains(needle))
                    .map(Map.Entry::getKey)
                    .limit(limit)
                    .toList();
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

        @Override
        public List<Card> findAllByCustomerIds(Collection<UUID> customerIds) {
            return findAll().stream()
                    .filter(card -> customerIds.contains(card.customerId()))
                    .toList();
        }
    }
}
