package com.keepcard.production.application;

import com.keepcard.card.RedeemedUnits;
import com.keepcard.card.SalesLedger;
import com.keepcard.card.SoldUnits;
import com.keepcard.catalog.CatalogProduct;
import com.keepcard.catalog.ProductCatalog;
import com.keepcard.production.application.ProductionInsights.Day;
import com.keepcard.production.application.ProductionInsights.Made;
import com.keepcard.production.application.ProductionInsights.Rewards;
import com.keepcard.production.application.ProductionInsights.Stock;
import com.keepcard.production.domain.ProductionEntry;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;
import org.springframework.transaction.annotation.Transactional;

/** Compares a month of production with what was sold or handed out as rewards, for the admin panel. */
public class SummarizeProduction {

    private static final LocalDate BEGINNING = LocalDate.EPOCH;

    private final ProductionRepository production;
    private final SalesLedger sales;
    private final ProductCatalog catalog;
    private final Clock clock;

    /**
     * Creates the use case.
     *
     * @param production production storage
     * @param sales what the store sold
     * @param catalog the products' current production costs
     * @param clock time source
     */
    public SummarizeProduction(
            ProductionRepository production, SalesLedger sales, ProductCatalog catalog, Clock clock) {
        this.production = production;
        this.sales = sales;
        this.catalog = catalog;
        this.clock = clock;
    }

    /**
     * Summarizes one month. The stock counts every day ever recorded, so the first day of a month starts with what
     * was left from the months before; units handed out as rewards leave it like sold ones. Choosing products leaves
     * the others out of every number, the stock included.
     *
     * @param requested the month, or {@code null} for the current one in the store's time zone
     * @param products the products to count; empty counts every product
     * @return the summary; a month in the future has no days
     */
    @Transactional(readOnly = true)
    public ProductionInsights handle(@Nullable YearMonth requested, Set<UUID> products) {
        var today = LocalDate.now(clock.withZone(ProductionEntry.STORE_ZONE));
        var month = requested == null ? YearMonth.from(today) : requested;
        var first = month.atDay(1);
        var last = month.atEndOfMonth().isAfter(today) ? today : month.atEndOfMonth();
        var made = only(production.findBetween(BEGINNING, last), products, ProductionEntry::productId);
        var sold = only(sales.soldBetween(BEGINNING, last), products, SoldUnits::productId);
        var redeemed = only(sales.redeemedBetween(BEGINNING, last), products, RedeemedUnits::productId);
        var costs = currentCosts(made, sold, redeemed);

        var stock = new HashMap<UUID, Long>();
        made.stream().filter(entry -> entry.day().isBefore(first)).forEach(entry -> add(stock, entry));
        sold.stream().filter(units -> units.day().isBefore(first)).forEach(units -> remove(stock, units));
        redeemed.stream().filter(units -> units.day().isBefore(first)).forEach(units -> remove(stock, units));

        var madeByDay = made.stream()
                .filter(entry -> !entry.day().isBefore(first))
                .collect(Collectors.groupingBy(ProductionEntry::day));
        var soldByDay = sold.stream()
                .filter(units -> !units.day().isBefore(first))
                .collect(Collectors.groupingBy(SoldUnits::day));
        var redeemedByDay = redeemed.stream()
                .filter(units -> !units.day().isBefore(first))
                .collect(Collectors.groupingBy(RedeemedUnits::day));
        var days = new ArrayList<Day>();
        for (var day = first; !day.isAfter(last); day = day.plusDays(1)) {
            var dayMade = madeByDay.getOrDefault(day, List.of());
            dayMade.forEach(entry -> add(stock, entry));
            soldByDay.getOrDefault(day, List.of()).forEach(units -> remove(stock, units));
            var dayRedeemed = redeemedByDay.getOrDefault(day, List.of());
            dayRedeemed.forEach(units -> remove(stock, units));
            days.add(new Day(day, lines(dayMade), rewards(dayRedeemed), valued(stock, costs)));
        }

        var monthMade = madeByDay.values().stream().flatMap(List::stream).toList();
        var soldCost = soldByDay.values().stream()
                .flatMap(List::stream)
                .mapToLong(units -> units.quantity() * costs.getOrDefault(units.productId(), 0))
                .sum();
        return new ProductionInsights(
                month,
                monthMade.stream().mapToLong(ProductionEntry::quantity).sum(),
                monthMade.stream().mapToLong(ProductionEntry::cost).sum(),
                madeByDay.size(),
                days.isEmpty() ? new Stock(0, 0) : days.getLast().stock(),
                soldCost,
                rewards(redeemedByDay.values().stream().flatMap(List::stream).toList()),
                days);
    }

    private static <T> List<T> only(List<T> items, Set<UUID> products, Function<T, UUID> productId) {
        return products.isEmpty()
                ? items
                : items.stream()
                        .filter(item -> products.contains(productId.apply(item)))
                        .toList();
    }

    private Map<UUID, Integer> currentCosts(
            List<ProductionEntry> made, List<SoldUnits> sold, List<RedeemedUnits> redeemed) {
        var productIds = new HashSet<UUID>();
        made.forEach(entry -> productIds.add(entry.productId()));
        sold.forEach(units -> productIds.add(units.productId()));
        redeemed.forEach(units -> productIds.add(units.productId()));
        return catalog.findAllById(productIds).values().stream()
                .collect(Collectors.toMap(CatalogProduct::id, CatalogProduct::productionCost));
    }

    private static void add(Map<UUID, Long> stock, ProductionEntry entry) {
        stock.merge(entry.productId(), (long) entry.quantity(), Long::sum);
    }

    private static void remove(Map<UUID, Long> stock, SoldUnits units) {
        stock.merge(units.productId(), -units.quantity(), Long::sum);
    }

    private static void remove(Map<UUID, Long> stock, RedeemedUnits units) {
        stock.merge(units.productId(), -units.quantity(), Long::sum);
    }

    private static Rewards rewards(List<RedeemedUnits> redeemed) {
        return new Rewards(
                redeemed.stream().mapToLong(RedeemedUnits::quantity).sum(),
                redeemed.stream().mapToLong(RedeemedUnits::cost).sum());
    }

    private static List<Made> lines(List<ProductionEntry> entries) {
        return entries.stream()
                .sorted(Comparator.comparing(ProductionEntry::productId))
                .map(entry -> new Made(entry.productId(), entry.quantity(), entry.cost()))
                .toList();
    }

    private static Stock valued(Map<UUID, Long> stock, Map<UUID, Integer> costs) {
        var quantity = stock.values().stream().mapToLong(Long::longValue).sum();
        var value = stock.entrySet().stream()
                .mapToLong(entry -> entry.getValue() * costs.getOrDefault(entry.getKey(), 0))
                .sum();
        return new Stock(quantity, value);
    }
}
