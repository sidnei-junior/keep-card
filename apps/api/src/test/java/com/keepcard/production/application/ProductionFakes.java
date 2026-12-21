package com.keepcard.production.application;

import com.keepcard.card.RedeemedUnits;
import com.keepcard.card.SalesLedger;
import com.keepcard.card.SoldUnits;
import com.keepcard.catalog.CatalogProduct;
import com.keepcard.catalog.ProductCatalog;
import com.keepcard.catalog.ProductColor;
import com.keepcard.production.domain.ProductionEntry;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

final class ProductionFakes {

    private ProductionFakes() {}

    static final class InMemoryProduction implements ProductionRepository {

        final List<ProductionEntry> entries = new ArrayList<>();

        @Override
        public List<ProductionEntry> findBetween(LocalDate from, LocalDate to) {
            return entries.stream()
                    .filter(entry -> !entry.day().isBefore(from) && !entry.day().isAfter(to))
                    .toList();
        }

        @Override
        public void replaceDay(LocalDate day, List<ProductionEntry> dayEntries, Instant recordedAt) {
            entries.removeIf(entry -> entry.day().equals(day));
            entries.addAll(dayEntries);
        }
    }

    static final class InMemoryCatalog implements ProductCatalog {

        final Map<UUID, CatalogProduct> byId = new HashMap<>();

        CatalogProduct add(String name, int productionCost) {
            var product = new CatalogProduct(
                    UUID.randomUUID(), name, 600, 100, null, true, ProductColor.PINK, productionCost);
            byId.put(product.id(), product);
            return product;
        }

        void changeCost(UUID id, int productionCost) {
            var product = byId.get(id);
            byId.put(
                    id,
                    new CatalogProduct(
                            id,
                            product.name(),
                            product.price(),
                            product.stampValue(),
                            product.rewardCost(),
                            product.active(),
                            product.color(),
                            productionCost));
        }

        @Override
        public Map<UUID, CatalogProduct> findAllById(Collection<UUID> productIds) {
            return productIds.stream()
                    .filter(byId::containsKey)
                    .map(byId::get)
                    .collect(Collectors.toMap(CatalogProduct::id, Function.identity()));
        }

        @Override
        public List<CatalogProduct> findRewards() {
            return List.of();
        }
    }

    static final class InMemorySales implements SalesLedger {

        final List<SoldUnits> sold = new ArrayList<>();
        final List<RedeemedUnits> redeemed = new ArrayList<>();

        void sell(String day, UUID productId, long quantity) {
            sold.add(new SoldUnits(LocalDate.parse(day), productId, quantity));
        }

        void redeem(String day, UUID productId, long quantity, long cost) {
            redeemed.add(new RedeemedUnits(LocalDate.parse(day), productId, quantity, cost));
        }

        @Override
        public List<SoldUnits> soldBetween(LocalDate from, LocalDate to) {
            return sold.stream()
                    .filter(units -> !units.day().isBefore(from) && !units.day().isAfter(to))
                    .toList();
        }

        @Override
        public List<RedeemedUnits> redeemedBetween(LocalDate from, LocalDate to) {
            return redeemed.stream()
                    .filter(units -> !units.day().isBefore(from) && !units.day().isAfter(to))
                    .toList();
        }
    }
}
