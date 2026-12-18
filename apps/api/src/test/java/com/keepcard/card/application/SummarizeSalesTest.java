package com.keepcard.card.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.keepcard.card.application.CardFakes.InMemoryCatalog;
import com.keepcard.card.application.CardFakes.InMemoryPurchases;
import com.keepcard.card.application.SalesSummary.PreviousPeriod;
import com.keepcard.card.application.SalesSummary.ProductSales;
import com.keepcard.card.application.SalesSummary.Totals;
import com.keepcard.card.domain.Purchase;
import com.keepcard.card.domain.PurchaseItem;
import com.keepcard.catalog.CatalogProduct;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SummarizeSalesTest {

    private static final YearMonth DECEMBER = YearMonth.of(2026, 12);

    private final InMemoryPurchases purchases = new InMemoryPurchases();
    private final InMemoryCatalog catalog = new InMemoryCatalog();
    private final CatalogProduct nutella = catalog.add("Nutella", 600, 100, true);
    private final CatalogProduct maracuja = catalog.add("Maracujá", 800, 100, false);

    private SummarizeSales at(String instant) {
        return new SummarizeSales(purchases, catalog, Clock.fixed(Instant.parse(instant), ZoneOffset.UTC));
    }

    private static PurchaseItem item(CatalogProduct product, int unitPrice, int quantity) {
        return new PurchaseItem(product.id(), "Nome antigo", unitPrice, 100, quantity);
    }

    private Purchase buy(String day, PurchaseItem... items) {
        var purchase = Purchase.register(UUID.randomUUID(), LocalDate.parse(day), List.of(items), CardFakes.NOW);
        purchases.save(purchase);
        return purchase;
    }

    @Test
    void sumsTheMonthPerDayAndProductWithCurrentNamesAndPaidPrices() {
        buy("2026-12-09", item(nutella, 500, 2));
        buy("2026-12-12", item(nutella, 600, 1), item(maracuja, 800, 5));
        buy("2026-12-12", item(nutella, 600, 1));
        purchases.save(buy("2026-12-12", item(nutella, 600, 90)).cancel(CardFakes.NOW));
        buy("2027-01-01", item(nutella, 600, 90));

        var summary = at("2026-12-13T12:00:00Z").handle(DECEMBER, Set.of());

        assertThat(summary.month()).isEqualTo(DECEMBER);
        assertThat(summary.total()).isEqualTo(new Totals(9, 6200));
        assertThat(summary.products())
                .containsExactly(
                        new ProductSales(maracuja.id(), "Maracujá", new Totals(5, 4000)),
                        new ProductSales(nutella.id(), "Nutella", new Totals(4, 2200)));
        assertThat(summary.days())
                .containsExactly(
                        new DailySales(LocalDate.parse("2026-12-09"), nutella.id(), 2, 1000),
                        new DailySales(LocalDate.parse("2026-12-12"), nutella.id(), 2, 1200),
                        new DailySales(LocalDate.parse("2026-12-12"), maracuja.id(), 5, 4000));
    }

    @Test
    void countsOnlyTheChosenProductsButRanksThemAll() {
        var unknown = UUID.randomUUID();
        buy("2026-11-10", item(nutella, 600, 3), item(maracuja, 800, 7));
        buy("2026-12-09", item(nutella, 600, 2));
        buy("2026-12-12", item(nutella, 600, 1), item(maracuja, 800, 5));

        var summary = at("2026-12-13T12:00:00Z").handle(DECEMBER, Set.of(nutella.id(), unknown));

        assertThat(summary.total()).isEqualTo(new Totals(3, 1800));
        assertThat(summary.products())
                .containsExactly(
                        new ProductSales(maracuja.id(), "Maracujá", new Totals(5, 4000)),
                        new ProductSales(nutella.id(), "Nutella", new Totals(3, 1800)));
        assertThat(summary.days())
                .containsExactly(
                        new DailySales(LocalDate.parse("2026-12-09"), nutella.id(), 2, 1200),
                        new DailySales(LocalDate.parse("2026-12-12"), nutella.id(), 1, 600));
        assertThat(summary.previous().total()).isEqualTo(new Totals(3, 1800));
    }

    @Test
    void anUnknownProductCountsNothing() {
        buy("2026-11-10", item(nutella, 600, 3));
        buy("2026-12-09", item(nutella, 600, 2));

        var summary = at("2026-12-13T12:00:00Z").handle(DECEMBER, Set.of(UUID.randomUUID()));

        assertThat(summary.total()).isEqualTo(new Totals(0, 0));
        assertThat(summary.days()).isEmpty();
        assertThat(summary.previous().total()).isEqualTo(new Totals(0, 0));
        assertThat(summary.products()).hasSize(1);
    }

    @ParameterizedTest
    @CsvSource({
        "2026-12-13T12:00:00Z, 2026-12, 2026-11-01, 2026-11-13",
        "2026-12-31T12:00:00Z, 2026-12, 2026-11-01, 2026-11-30",
        "2026-12-13T12:00:00Z, 2026-11, 2026-10-01, 2026-10-31",
        "2027-03-30T12:00:00Z, 2027-03, 2027-02-01, 2027-02-28",
        "2027-02-28T12:00:00Z, 2027-02, 2027-01-01, 2027-01-31",
        "2027-01-05T12:00:00Z, 2027-01, 2026-12-01, 2026-12-05"
    })
    void comparesARunningMonthWithTheSameDaysOfTheOneBefore(String now, YearMonth month, LocalDate from, LocalDate to) {
        buy(from.toString(), item(nutella, 600, 1));
        buy(to.toString(), item(nutella, 600, 2));
        buy(to.plusDays(1).toString(), item(nutella, 600, 50));
        buy(from.minusDays(1).toString(), item(nutella, 600, 50));

        assertThat(at(now).handle(month, Set.of()).previous())
                .isEqualTo(new PreviousPeriod(from, to, new Totals(3, 1800)));
    }

    @Test
    void usesTheCurrentMonthInSaoPauloByDefault() {
        var summary = at("2026-12-01T01:00:00Z").handle(null, Set.of());

        assertThat(summary.month()).isEqualTo(YearMonth.of(2026, 11));
        assertThat(summary.total()).isEqualTo(new Totals(0, 0));
        assertThat(summary.products()).isEmpty();
        assertThat(summary.days()).isEmpty();
    }
}
