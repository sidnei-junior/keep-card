package com.keepcard.production.application;

import com.keepcard.catalog.ProductCatalog;
import com.keepcard.production.domain.ProductionEntry;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.transaction.annotation.Transactional;

/** Records what was made on a day, replacing what the admin saved for it before. */
public class RecordProduction {

    private final ProductionRepository production;
    private final ProductCatalog catalog;
    private final Clock clock;

    /**
     * Creates the use case.
     *
     * @param production production storage
     * @param catalog products and their current production cost
     * @param clock time source
     */
    public RecordProduction(ProductionRepository production, ProductCatalog catalog, Clock clock) {
        this.production = production;
        this.catalog = catalog;
        this.clock = clock;
    }

    /**
     * Replaces the day's production. Products already recorded that day keep the cost copied then; new ones copy the
     * catalog's current cost.
     *
     * @param day the day
     * @param quantities units per product; a product with {@code 0} or left out has no entry that day
     * @return the day as stored
     * @throws ProductionDateInFutureException when the day is after today in the store's time zone
     * @throws UnknownProductException when a product does not exist
     */
    @Transactional
    public ProductionDay handle(LocalDate day, Map<UUID, Integer> quantities) {
        if (day.isAfter(LocalDate.now(clock.withZone(ProductionEntry.STORE_ZONE)))) {
            throw new ProductionDateInFutureException(day);
        }
        var made = quantities.entrySet().stream()
                .filter(entry -> entry.getValue() > 0)
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
        var products = catalog.findAllById(made.keySet());
        for (var productId : made.keySet()) {
            if (!products.containsKey(productId)) {
                throw new UnknownProductException(productId);
            }
        }
        var recorded = production.findBetween(day, day).stream()
                .collect(Collectors.toMap(ProductionEntry::productId, Function.identity()));
        var entries = made.entrySet().stream()
                .map(entry -> {
                    var before = recorded.get(entry.getKey());
                    var unitCost = before == null ? products.get(entry.getKey()).productionCost() : before.unitCost();
                    return new ProductionEntry(day, entry.getKey(), entry.getValue(), unitCost);
                })
                .toList();
        production.replaceDay(day, entries, clock.instant());
        return ProductionDays.of(entries, catalog).stream()
                .findFirst()
                .orElseGet(() -> new ProductionDay(day, List.of()));
    }
}
