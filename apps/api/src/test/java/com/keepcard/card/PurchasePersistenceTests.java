package com.keepcard.card;

import static org.assertj.core.api.Assertions.assertThat;

import com.keepcard.TestcontainersConfiguration;
import com.keepcard.card.application.IssueCard;
import com.keepcard.card.application.Paged;
import com.keepcard.card.application.PurchaseFilter;
import com.keepcard.card.application.PurchaseRepository;
import com.keepcard.card.application.StampLedger;
import com.keepcard.card.domain.Purchase;
import com.keepcard.card.domain.PurchaseItem;
import com.keepcard.card.domain.StampEntry;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.support.TransactionTemplate;

@Tag("integration")
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class PurchasePersistenceTests {

    private static final Instant NOW = Instant.now().truncatedTo(ChronoUnit.MICROS);
    private static final LocalDate TODAY = LocalDate.parse("2026-12-04");

    @Autowired
    private IssueCard issueCard;

    @Autowired
    private PurchaseRepository purchases;

    @Autowired
    private StampLedger ledger;

    @Autowired
    private TransactionTemplate transaction;

    @Autowired
    private SalesLedger salesLedger;

    private static PurchaseItem item(String name, int stampValue, int quantity) {
        return new PurchaseItem(UUID.randomUUID(), name, 300, stampValue, quantity);
    }

    @Test
    void storesPurchasesWithTheirItemsInOrderAndReplacesThemOnEdit() {
        var customerId =
                issueCard.toNewCustomer("Compra Teste", null).owner().customer().id();
        var older = Purchase.register(customerId, TODAY.minusDays(2), List.of(item("Uva", 70, 1)), NOW);
        var newer = Purchase.register(
                customerId, TODAY, List.of(item("Ninho", 100, 2), item("Uva", 70, 3), item("Coco", 50, 1)), NOW);
        purchases.save(older);
        purchases.save(newer);

        assertThat(purchases.findById(newer.id())).contains(newer);
        assertThat(purchases.findByCustomer(customerId)).containsExactly(newer, older);
        assertThat(purchases.findRecent(1)).hasSize(1);

        var edited = newer.edit(TODAY.minusDays(1), List.of(item("Morango", 100, 1)), NOW.plusSeconds(1));
        purchases.save(edited);
        var cancelled = older.cancel(NOW.plusSeconds(2));
        purchases.save(cancelled);

        assertThat(purchases.findById(newer.id())).contains(edited);
        assertThat(purchases.findById(older.id())).contains(cancelled);
    }

    @Test
    void pagesThroughThePurchasesThatMatchAFilter() {
        var customerId = issueCard
                .toNewCustomer("Compra Paginada", null)
                .owner()
                .customer()
                .id();
        var day = LocalDate.parse("2020-03-10");
        var first = Purchase.register(customerId, day, List.of(item("Uva", 70, 1), item("Coco", 50, 1)), NOW);
        var second = Purchase.register(customerId, day, List.of(item("Uva", 70, 2)), NOW.plusSeconds(1));
        var paid = Purchase.register(customerId, day, List.of(item("Uva", 70, 3)), NOW.plusSeconds(2))
                .markPaid(NOW.plusSeconds(3));
        var cancelled = Purchase.register(customerId, day, List.of(item("Uva", 70, 4)), NOW.plusSeconds(4))
                .cancel(NOW.plusSeconds(5));
        var nextDay = Purchase.register(customerId, day.plusDays(1), List.of(item("Uva", 70, 5)), NOW);
        List.of(first, second, paid, cancelled, nextDay).forEach(purchases::save);
        var mine = new PurchaseFilter(customerId, null, null);
        var ofTheDay = new PurchaseFilter(null, null, day);
        var uncheckedOfTheDay = new PurchaseFilter(null, Purchase.Payment.UNCHECKED, day);

        assertThat(purchases.findPage(mine, 1, 2)).isEqualTo(new Paged<>(List.of(nextDay, cancelled), 5));
        assertThat(purchases.findPage(mine, 2, 2)).isEqualTo(new Paged<>(List.of(paid, second), 5));
        assertThat(purchases.findPage(mine, 3, 2)).isEqualTo(new Paged<>(List.of(first), 5));
        assertThat(purchases.findPage(mine, 4, 2)).isEqualTo(new Paged<>(List.of(), 5));
        assertThat(purchases.findPage(ofTheDay, 1, 50))
                .isEqualTo(new Paged<>(List.of(cancelled, paid, second, first), 4));
        assertThat(purchases.findPage(uncheckedOfTheDay, 1, 50)).isEqualTo(new Paged<>(List.of(second, first), 2));
    }

    @Test
    void tellsOtherModulesWhatWasSoldPerDayAndProduct() {
        var customerId = issueCard
                .toNewCustomer("Vendas Ledger", null)
                .owner()
                .customer()
                .id();
        var day = LocalDate.parse("2031-03-10");
        var uva = item("Uva", 70, 2);
        purchases.save(Purchase.register(customerId, day, List.of(uva), NOW));
        purchases.save(Purchase.register(customerId, day, List.of(uva), NOW));
        purchases.save(Purchase.register(customerId, day.plusDays(1), List.of(uva), NOW)
                .cancel(NOW));

        assertThat(salesLedger.soldBetween(day, day.plusDays(1)))
                .containsExactly(new SoldUnits(day, uva.productId(), 4));
    }

    @Test
    void sumsTheLedgerPerCustomer() {
        var ana = issueCard.toNewCustomer("Ledger Ana", null).owner().customer().id();
        var bia = issueCard.toNewCustomer("Ledger Bia", null).owner().customer().id();
        var purchase = Purchase.register(ana, TODAY, List.of(item("Uva", 70, 3)), NOW);
        var edited = purchase.edit(TODAY, List.of(item("Uva", 70, 1)), NOW);
        transaction.executeWithoutResult(status -> {
            purchases.save(purchase);
            ledger.append(StampEntry.credit(purchase, NOW));
            ledger.append(StampEntry.reversal(purchase, NOW));
            ledger.append(StampEntry.credit(edited, NOW));
        });

        assertThat(ledger.earnedBy(List.of(ana, bia))).containsExactlyInAnyOrderEntriesOf(Map.of(ana, 70, bia, 0));
        assertThat(ledger.earnedBy(List.of())).isEmpty();
    }
}
