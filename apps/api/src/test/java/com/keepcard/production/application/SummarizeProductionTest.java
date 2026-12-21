package com.keepcard.production.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.keepcard.catalog.CatalogProduct;
import com.keepcard.production.application.ProductionFakes.InMemoryCatalog;
import com.keepcard.production.application.ProductionFakes.InMemoryProduction;
import com.keepcard.production.application.ProductionFakes.InMemorySales;
import com.keepcard.production.application.ProductionInsights.Made;
import com.keepcard.production.application.ProductionInsights.Rewards;
import com.keepcard.production.application.ProductionInsights.Stock;
import com.keepcard.production.domain.ProductionEntry;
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

class SummarizeProductionTest {

    private static final YearMonth DECEMBER = YearMonth.of(2026, 12);

    private final InMemoryProduction production = new InMemoryProduction();
    private final InMemorySales sales = new InMemorySales();
    private final InMemoryCatalog catalog = new InMemoryCatalog();
    private final CatalogProduct nutella = catalog.add("Nutella", 300);
    private final CatalogProduct uva = catalog.add("Uva", 200);

    private SummarizeProduction at(String instant) {
        return new SummarizeProduction(production, sales, catalog, Clock.fixed(Instant.parse(instant), ZoneOffset.UTC));
    }

    private void make(String day, CatalogProduct product, int quantity, int unitCost) {
        production.entries.add(new ProductionEntry(LocalDate.parse(day), product.id(), quantity, unitCost));
    }

    @Test
    void carriesTheStockFromEarlierMonthsAndListsEveryDayUpToToday() {
        make("2026-11-20", nutella, 10, 250);
        sales.sell("2026-11-25", nutella.id(), 4);
        make("2026-12-02", nutella, 20, 250);
        make("2026-12-02", uva, 5, 200);
        sales.sell("2026-12-02", uva.id(), 2);
        sales.sell("2026-12-03", nutella.id(), 3);
        make("2026-12-04", uva, 99, 200);

        var insights = at("2026-12-03T15:00:00Z").handle(DECEMBER, Set.of());

        assertThat(insights.days()).hasSize(3);
        assertThat(insights.days().getFirst().stock()).isEqualTo(new Stock(6, 1800));
        assertThat(insights.days().get(1).made())
                .containsExactlyInAnyOrder(new Made(nutella.id(), 20, 5000), new Made(uva.id(), 5, 1000));
        assertThat(insights.days().get(1).stock()).isEqualTo(new Stock(29, 26 * 300 + 3 * 200));
        assertThat(insights.days().getLast().made()).isEmpty();
        assertThat(insights.stock()).isEqualTo(new Stock(26, 23 * 300 + 3 * 200));
        assertThat(insights.quantity()).isEqualTo(25);
        assertThat(insights.cost()).isEqualTo(6000);
        assertThat(insights.batches()).isEqualTo(1);
        assertThat(insights.soldCost()).isEqualTo(3 * 300 + 2 * 200);
    }

    @Test
    void countsOnlyTheChosenProductsInEveryNumber() {
        make("2026-11-20", nutella, 10, 250);
        make("2026-11-20", uva, 40, 200);
        sales.sell("2026-11-25", nutella.id(), 4);
        make("2026-12-02", nutella, 20, 250);
        make("2026-12-03", uva, 5, 200);
        sales.sell("2026-12-02", uva.id(), 2);
        sales.sell("2026-12-03", nutella.id(), 3);

        var insights = at("2026-12-03T15:00:00Z").handle(DECEMBER, Set.of(nutella.id()));

        assertThat(insights.days().getFirst().stock()).isEqualTo(new Stock(6, 1800));
        assertThat(insights.days().get(1).made()).containsExactly(new Made(nutella.id(), 20, 5000));
        assertThat(insights.days().getLast().made()).isEmpty();
        assertThat(insights.stock()).isEqualTo(new Stock(23, 23 * 300));
        assertThat(insights.quantity()).isEqualTo(20);
        assertThat(insights.cost()).isEqualTo(5000);
        assertThat(insights.batches()).isEqualTo(1);
        assertThat(insights.soldCost()).isEqualTo(3 * 300);
    }

    @Test
    void anUnknownProductCountsNothing() {
        make("2026-12-02", nutella, 20, 250);
        sales.sell("2026-12-02", nutella.id(), 2);

        var insights = at("2026-12-03T15:00:00Z").handle(DECEMBER, Set.of(UUID.randomUUID()));

        assertThat(insights.days()).hasSize(3).allSatisfy(day -> {
            assertThat(day.made()).isEmpty();
            assertThat(day.stock()).isEqualTo(new Stock(0, 0));
        });
        assertThat(insights.quantity()).isZero();
        assertThat(insights.batches()).isZero();
        assertThat(insights.soldCost()).isZero();
    }

    @Test
    void valuesStockAndSoldUnitsAtTheCurrentCost() {
        make("2026-12-01", nutella, 10, 250);
        sales.sell("2026-12-01", nutella.id(), 2);
        catalog.changeCost(nutella.id(), 500);

        var insights = at("2026-12-31T12:00:00Z").handle(DECEMBER, Set.of());

        assertThat(insights.cost()).isEqualTo(2500);
        assertThat(insights.stock()).isEqualTo(new Stock(8, 4000));
        assertThat(insights.soldCost()).isEqualTo(1000);
    }

    @Test
    void goesNegativeWhenProductionIsMissing() {
        sales.sell("2026-12-05", uva.id(), 3);

        var insights = at("2026-12-10T12:00:00Z").handle(DECEMBER, Set.of());

        assertThat(insights.stock()).isEqualTo(new Stock(-3, -600));
        assertThat(insights.days().get(3).stock().quantity()).isZero();
        assertThat(insights.days().get(4).stock().quantity()).isEqualTo(-3);
    }

    @ParameterizedTest
    @CsvSource({"2026-11, 30", "2026-12, 17", "2027-01, 0"})
    void listsDaysOnlyUpToTodayInTheStoreTimeZone(String month, int days) {
        var insights = at("2026-12-18T02:00:00Z").handle(YearMonth.parse(month), Set.of());

        assertThat(insights.days()).hasSize(days);
    }

    @Test
    void defaultsToTheCurrentMonthAndAnEmptyStock() {
        var insights = at("2026-12-01T12:00:00Z").handle(null, Set.of());

        assertThat(insights.month()).isEqualTo(DECEMBER);
        assertThat(insights.days()).extracting(ProductionInsights.Day::day).containsExactly(DECEMBER.atDay(1));
        assertThat(insights.stock()).isEqualTo(new Stock(0, 0));
        assertThat(insights.days().getFirst().made()).isEqualTo(List.of());
    }

    @Test
    void takesRedeemedUnitsOutOfTheStockWithoutCountingThemAsSold() {
        make("2026-11-20", nutella, 10, 250);
        sales.redeem("2026-11-25", nutella.id(), 1, 250);
        make("2026-12-02", uva, 5, 200);
        sales.sell("2026-12-02", uva.id(), 1);
        sales.redeem("2026-12-03", uva.id(), 2, 360);
        sales.redeem("2026-12-03", nutella.id(), 1, 250);

        var insights = at("2026-12-03T15:00:00Z").handle(DECEMBER, Set.of());

        assertThat(insights.days().getFirst().stock()).isEqualTo(new Stock(9, 9 * 300));
        assertThat(insights.days().get(1).stock()).isEqualTo(new Stock(13, 9 * 300 + 4 * 200));
        assertThat(insights.stock()).isEqualTo(new Stock(10, 8 * 300 + 2 * 200));
        assertThat(insights.soldCost()).isEqualTo(200);
    }

    @Test
    void reportsTheMonthsRewardsAtTheCostCopiedWhenRedeemed() {
        make("2026-11-20", nutella, 10, 250);
        sales.redeem("2026-11-25", nutella.id(), 1, 250);
        sales.redeem("2026-12-01", nutella.id(), 2, 500);
        sales.redeem("2026-12-03", uva.id(), 3, 540);
        catalog.changeCost(nutella.id(), 900);

        var everything = at("2026-12-03T15:00:00Z").handle(DECEMBER, Set.of());
        var onlyUva = at("2026-12-03T15:00:00Z").handle(DECEMBER, Set.of(uva.id()));

        assertThat(everything.rewards()).isEqualTo(new Rewards(5, 1040));
        assertThat(everything.days())
                .extracting(ProductionInsights.Day::rewards)
                .containsExactly(new Rewards(2, 500), new Rewards(0, 0), new Rewards(3, 540));
        assertThat(everything.soldCost()).isZero();
        assertThat(onlyUva.rewards()).isEqualTo(new Rewards(3, 540));
    }

    @Test
    void ignoresProductsNoLongerInTheCatalogWhenValuing() {
        var gone = catalog.add("Coco", 400);
        catalog.byId.remove(gone.id());
        make("2026-12-01", gone, 5, 400);

        var insights = at("2026-12-01T12:00:00Z").handle(DECEMBER, Set.of());

        assertThat(insights.stock()).isEqualTo(new Stock(5, 0));
    }
}
