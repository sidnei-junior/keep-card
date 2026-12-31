package com.keepcard.card.application;

import com.keepcard.card.domain.Card;
import com.keepcard.card.domain.Customer;
import com.keepcard.card.domain.Purchase;
import com.keepcard.card.domain.Redemption;
import com.keepcard.card.domain.StampEntry;
import com.keepcard.catalog.CatalogProduct;
import com.keepcard.catalog.ProductCatalog;
import com.keepcard.catalog.ProductColor;
import com.keepcard.identity.AccountDirectory;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;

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
        public Optional<Customer> lockById(UUID id) {
            return findById(id);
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
        public Optional<Card> findByNumber(long number) {
            return byId.values().stream()
                    .filter(card -> card.number() == number)
                    .findFirst();
        }

        @Override
        public List<Card> findAllByCustomerIds(Collection<UUID> customerIds) {
            return findAll().stream()
                    .filter(card -> customerIds.contains(card.customerId()))
                    .toList();
        }
    }

    static final class InMemoryPurchases implements PurchaseRepository {

        final Map<UUID, Purchase> byId = new LinkedHashMap<>();

        @Override
        public void save(Purchase purchase) {
            byId.put(purchase.id(), purchase);
        }

        @Override
        public Optional<Purchase> findById(UUID id) {
            return Optional.ofNullable(byId.get(id));
        }

        @Override
        public Optional<UUID> findCustomerOf(UUID id) {
            return findById(id).map(Purchase::customerId);
        }

        @Override
        public List<Purchase> findByCustomer(UUID customerId) {
            return newestFirst()
                    .filter(purchase -> purchase.customerId().equals(customerId))
                    .toList();
        }

        @Override
        public List<Purchase> findRecent(int limit) {
            return newestFirst().limit(limit).toList();
        }

        @Override
        public List<Purchase> findUnchecked() {
            return newestFirst()
                    .filter(purchase -> purchase.isActive() && purchase.payment() == Purchase.Payment.UNCHECKED)
                    .toList();
        }

        @Override
        public Paged<Purchase> findPage(PurchaseFilter filter, int page, int size) {
            var matching = newestFirst()
                    .filter(purchase ->
                            filter.customerId() == null || purchase.customerId().equals(filter.customerId()))
                    .filter(purchase ->
                            filter.payment() == null || (purchase.isActive() && purchase.payment() == filter.payment()))
                    .filter(purchase ->
                            filter.day() == null || purchase.purchasedOn().equals(filter.day()))
                    .toList();
            var items =
                    matching.stream().skip((long) (page - 1) * size).limit(size).toList();
            return new Paged<>(items, matching.size());
        }

        @Override
        public List<Purchase> findRecentPaid(int limit) {
            return newestFirst()
                    .filter(purchase -> purchase.isActive() && purchase.payment() == Purchase.Payment.PAID)
                    .limit(limit)
                    .toList();
        }

        @Override
        public List<DailySales> findDailySales(LocalDate from, LocalDate to) {
            var totals = new TreeMap<LocalDate, Map<UUID, DailySales>>();
            for (var purchase : byId.values()) {
                var day = purchase.purchasedOn();
                if (!purchase.isActive() || day.isBefore(from) || day.isAfter(to)) {
                    continue;
                }
                for (var item : purchase.items()) {
                    totals.computeIfAbsent(day, ignored -> new LinkedHashMap<>())
                            .merge(
                                    item.productId(),
                                    new DailySales(day, item.productId(), item.quantity(), item.total()),
                                    (left, right) -> new DailySales(
                                            day,
                                            left.productId(),
                                            left.quantity() + right.quantity(),
                                            left.revenue() + right.revenue()));
                }
            }
            return totals.values().stream()
                    .flatMap(sales -> sales.values().stream())
                    .toList();
        }

        private Stream<Purchase> newestFirst() {
            return byId.values().stream()
                    .sorted(Comparator.comparing(Purchase::purchasedOn)
                            .thenComparing(Purchase::createdAt)
                            .reversed());
        }
    }

    static final class InMemoryLedger implements StampLedger {

        final List<StampEntry> entries = new ArrayList<>();

        @Override
        public void append(StampEntry entry) {
            entries.add(entry);
        }

        @Override
        public Map<UUID, Integer> earnedBy(Collection<UUID> customerIds) {
            var earned = new HashMap<UUID, Integer>();
            customerIds.forEach(id -> earned.put(id, 0));
            entries.stream()
                    .filter(entry -> customerIds.contains(entry.customerId()))
                    .forEach(entry -> earned.merge(entry.customerId(), entry.amount(), Integer::sum));
            return earned;
        }
    }

    static final class InMemoryRedemptions implements RedemptionRepository {

        final Map<UUID, Redemption> byId = new LinkedHashMap<>();

        @Override
        public void save(Redemption redemption) {
            byId.put(redemption.id(), redemption);
        }

        @Override
        public Optional<Redemption> findById(UUID id) {
            return Optional.ofNullable(byId.get(id));
        }

        @Override
        public Optional<UUID> findCustomerOf(UUID id) {
            return findById(id).map(Redemption::customerId);
        }

        @Override
        public Map<UUID, Integer> redeemedBy(Collection<UUID> customerIds) {
            var redeemed = new HashMap<UUID, Integer>();
            customerIds.forEach(id -> redeemed.put(id, 0));
            byId.values().stream()
                    .filter(Redemption::isActive)
                    .flatMap(redemption -> redemption.parts().stream())
                    .filter(part -> customerIds.contains(part.customerId()))
                    .forEach(part -> redeemed.merge(part.customerId(), part.amount(), Integer::sum));
            return redeemed;
        }

        @Override
        public List<Redemption> findByCustomers(Collection<UUID> customerIds) {
            return newestFirst(byId.values().stream().filter(r -> customerIds.contains(r.customerId())));
        }

        @Override
        public List<Redemption> findRecent(int limit) {
            return newestFirst(byId.values().stream()).stream().limit(limit).toList();
        }

        @Override
        public List<RedeemedProduct> findActiveBetween(Instant from, Instant to) {
            return byId.values().stream()
                    .filter(Redemption::isActive)
                    .filter(r -> !r.createdAt().isBefore(from) && r.createdAt().isBefore(to))
                    .map(r -> new RedeemedProduct(r.createdAt(), r.productId(), r.productionCost()))
                    .toList();
        }

        private static List<Redemption> newestFirst(Stream<Redemption> redemptions) {
            return redemptions
                    .sorted(Comparator.comparing(Redemption::createdAt).reversed())
                    .toList();
        }
    }

    static final class InMemoryCatalog implements ProductCatalog {

        final Map<UUID, CatalogProduct> byId = new HashMap<>();

        CatalogProduct add(String name, int price, int stampValue, boolean active) {
            return add(name, price, stampValue, null, active);
        }

        CatalogProduct add(String name, int price, int stampValue, @Nullable Integer rewardCost, boolean active) {
            var product = new CatalogProduct(
                    UUID.randomUUID(), name, price, stampValue, rewardCost, active, ProductColor.PINK, 300);
            byId.put(product.id(), product);
            return product;
        }

        @Override
        public Map<UUID, CatalogProduct> findAllById(Collection<UUID> productIds) {
            var found = new HashMap<UUID, CatalogProduct>();
            productIds.stream().filter(byId::containsKey).forEach(id -> found.put(id, byId.get(id)));
            return found;
        }

        @Override
        public List<CatalogProduct> findRewards() {
            return byId.values().stream()
                    .filter(CatalogProduct::isRedeemable)
                    .sorted(Comparator.comparing(
                                    CatalogProduct::rewardCost, Comparator.nullsLast(Comparator.naturalOrder()))
                            .thenComparing(CatalogProduct::name))
                    .toList();
        }
    }
}
