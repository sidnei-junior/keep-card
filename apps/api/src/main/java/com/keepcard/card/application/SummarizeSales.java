package com.keepcard.card.application;

import com.keepcard.card.application.SalesSummary.PreviousPeriod;
import com.keepcard.card.application.SalesSummary.ProductSales;
import com.keepcard.card.application.SalesSummary.Totals;
import com.keepcard.card.domain.Purchase;
import com.keepcard.catalog.CatalogProduct;
import com.keepcard.catalog.ProductCatalog;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;
import org.springframework.transaction.annotation.Transactional;

/** Summarizes a month of sales for the admin panel. */
public class SummarizeSales {

    private static final Comparator<ProductSales> BEST_SELLERS = Comparator.comparingLong(
                    (ProductSales product) -> product.total().quantity())
            .reversed()
            .thenComparing(ProductSales::name);

    private final PurchaseRepository purchases;
    private final ProductCatalog catalog;
    private final Clock clock;

    /**
     * Creates the use case.
     *
     * @param purchases purchase storage
     * @param catalog the products' current names
     * @param clock time source
     */
    public SummarizeSales(PurchaseRepository purchases, ProductCatalog catalog, Clock clock) {
        this.purchases = purchases;
        this.catalog = catalog;
        this.clock = clock;
    }

    /**
     * Summarizes one month. A running month is compared with the same days of the month before, so its first days
     * are not measured against a full month. The ranking keeps every product, so the panel can show the chosen ones
     * among the rest.
     *
     * @param requested the month, or {@code null} for the current one in the store's time zone
     * @param products the products to count; empty counts every product
     * @return the summary; a month without sales has zero totals and no days
     */
    @Transactional(readOnly = true)
    public SalesSummary handle(@Nullable YearMonth requested, Set<UUID> products) {
        var today = LocalDate.now(clock.withZone(Purchase.STORE_ZONE));
        var month = requested == null ? YearMonth.from(today) : requested;
        var days = purchases.findDailySales(month.atDay(1), month.atEndOfMonth());
        var chosen = only(days, products);
        return new SalesSummary(month, Totals.of(chosen), ranking(days), chosen, previous(month, today, products));
    }

    private static List<DailySales> only(List<DailySales> sales, Set<UUID> products) {
        return products.isEmpty()
                ? sales
                : sales.stream()
                        .filter(sale -> products.contains(sale.productId()))
                        .toList();
    }

    private List<ProductSales> ranking(List<DailySales> days) {
        var byProduct = days.stream().collect(Collectors.groupingBy(DailySales::productId));
        var names = catalog.findAllById(byProduct.keySet());
        return byProduct.entrySet().stream()
                .map(entry -> new ProductSales(
                        entry.getKey(), name(names.get(entry.getKey()), entry.getKey()), Totals.of(entry.getValue())))
                .sorted(BEST_SELLERS)
                .toList();
    }

    private static String name(@Nullable CatalogProduct product, UUID productId) {
        return product == null ? productId.toString() : product.name();
    }

    private PreviousPeriod previous(YearMonth month, LocalDate today, Set<UUID> products) {
        var before = month.minusMonths(1);
        var running = month.equals(YearMonth.from(today));
        var from = before.atDay(1);
        var to = running && today.getDayOfMonth() < Math.min(month.lengthOfMonth(), before.lengthOfMonth())
                ? before.atDay(today.getDayOfMonth())
                : before.atEndOfMonth();
        return new PreviousPeriod(from, to, Totals.of(only(purchases.findDailySales(from, to), products)));
    }
}
