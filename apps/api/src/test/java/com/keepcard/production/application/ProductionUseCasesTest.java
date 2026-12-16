package com.keepcard.production.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import com.keepcard.catalog.CatalogProduct;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ProductionUseCasesTest {

    private static final Instant NOW = Instant.parse("2026-12-16T02:00:00Z");
    private static final LocalDate TODAY = LocalDate.parse("2026-12-15");

    private final ProductionFakes.InMemoryProduction production = new ProductionFakes.InMemoryProduction();
    private final ProductionFakes.InMemoryCatalog catalog = new ProductionFakes.InMemoryCatalog();
    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
    private final RecordProduction recordProduction = new RecordProduction(production, catalog, clock);
    private final ListProduction listProduction = new ListProduction(production, catalog, clock);
    private final CatalogProduct ninho = catalog.add("Ninho", 300);
    private final CatalogProduct maracuja = catalog.add("Maracujá", 350);

    @Test
    void recordsADayCopyingTheCurrentCosts() {
        var day = recordProduction.handle(TODAY, Map.of(ninho.id(), 20, maracuja.id(), 10));

        assertThat(day.day()).isEqualTo(TODAY);
        assertThat(day.lines())
                .extracting(ProductionDay.Line::name, ProductionDay.Line::quantity, ProductionDay.Line::unitCost)
                .containsExactly(tuple("Maracujá", 10, 350), tuple("Ninho", 20, 300));
        assertThat(day.quantity()).isEqualTo(30);
        assertThat(day.cost()).isEqualTo(9_500);
    }

    @Test
    void editingADayKeepsTheCostsCopiedBeforeAndDropsZeros() {
        recordProduction.handle(TODAY, Map.of(ninho.id(), 20, maracuja.id(), 10));
        catalog.changeCost(ninho.id(), 400);
        catalog.changeCost(maracuja.id(), 400);

        var day = recordProduction.handle(TODAY, Map.of(ninho.id(), 25, maracuja.id(), 0));

        assertThat(day.lines()).singleElement().satisfies(line -> {
            assertThat(line.quantity()).isEqualTo(25);
            assertThat(line.unitCost()).isEqualTo(300);
        });
        assertThat(production.entries).hasSize(1);
    }

    @Test
    void newProductsOfAnEditedDayCopyTheCurrentCost() {
        recordProduction.handle(TODAY, Map.of(ninho.id(), 20));
        catalog.changeCost(maracuja.id(), 420);

        var day = recordProduction.handle(TODAY, Map.of(ninho.id(), 20, maracuja.id(), 5));

        assertThat(day.lines()).extracting(ProductionDay.Line::unitCost).containsExactly(420, 300);
    }

    @Test
    void anEmptyDayClearsIt() {
        recordProduction.handle(TODAY, Map.of(ninho.id(), 20));

        var day = recordProduction.handle(TODAY, Map.of());

        assertThat(day.lines()).isEmpty();
        assertThat(production.entries).isEmpty();
    }

    @Test
    void rejectsDaysAfterTodayInTheStoreTimeZone() {
        var tomorrow = TODAY.plusDays(1);

        assertThatThrownBy(() -> recordProduction.handle(tomorrow, Map.of(ninho.id(), 1)))
                .isInstanceOf(ProductionDateInFutureException.class);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 0})
    void rejectsUnknownProductsOnlyWhenTheyWereMade(int quantity) {
        var unknown = UUID.randomUUID();
        var quantities = Map.of(ninho.id(), 2, unknown, quantity);

        if (quantity > 0) {
            assertThatThrownBy(() -> recordProduction.handle(TODAY, quantities))
                    .isInstanceOfSatisfying(
                            UnknownProductException.class,
                            error -> assertThat(error.productId()).isEqualTo(unknown));
            assertThat(production.entries).isEmpty();
        } else {
            assertThat(recordProduction.handle(TODAY, quantities).lines()).hasSize(1);
        }
    }

    @Test
    void listsAMonthNewestDayFirst() {
        recordProduction.handle(LocalDate.parse("2026-12-01"), Map.of(ninho.id(), 10));
        recordProduction.handle(TODAY, Map.of(ninho.id(), 20, maracuja.id(), 4));
        recordProduction.handle(LocalDate.parse("2026-11-30"), Map.of(ninho.id(), 50));

        var month = listProduction.handle(YearMonth.parse("2026-12"));

        assertThat(month.days()).extracting(ProductionDay::day).containsExactly(TODAY, LocalDate.parse("2026-12-01"));
        assertThat(month.quantity()).isEqualTo(34);
        assertThat(month.cost()).isEqualTo(10_400);
    }

    @Test
    void listsTheCurrentMonthInTheStoreTimeZoneByDefault() {
        recordProduction.handle(TODAY, Map.of(ninho.id(), 1));

        assertThat(listProduction.handle(null).month()).isEqualTo(YearMonth.parse("2026-12"));
    }

    @Test
    void namesProductsMissingFromTheCatalogByTheirId() {
        recordProduction.handle(TODAY, Map.of(ninho.id(), 1));
        catalog.byId.clear();

        assertThat(listProduction.handle(null).days().getFirst().lines())
                .extracting(ProductionDay.Line::name)
                .containsExactly(ninho.id().toString());
    }
}
