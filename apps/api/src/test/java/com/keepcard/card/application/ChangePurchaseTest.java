package com.keepcard.card.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import com.keepcard.card.application.CardFakes.InMemoryAccountDirectory;
import com.keepcard.card.application.CardFakes.InMemoryCards;
import com.keepcard.card.application.CardFakes.InMemoryCatalog;
import com.keepcard.card.application.CardFakes.InMemoryCustomers;
import com.keepcard.card.application.CardFakes.InMemoryLedger;
import com.keepcard.card.application.CardFakes.InMemoryPurchases;
import com.keepcard.card.application.CardFakes.InMemoryRedemptions;
import com.keepcard.card.application.PurchaseLines.Line;
import com.keepcard.card.domain.Customer;
import com.keepcard.card.domain.Purchase;
import com.keepcard.card.domain.PurchaseItem;
import com.keepcard.card.domain.Redemption;
import com.keepcard.card.domain.StampEntry;
import com.keepcard.catalog.CatalogProduct;
import com.keepcard.catalog.ProductColor;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ChangePurchaseTest {

    private static final LocalDate TODAY = LocalDate.parse("2026-11-30");

    private final InMemoryCustomers customers = new InMemoryCustomers();
    private final InMemoryCards cards = new InMemoryCards();
    private final InMemoryPurchases purchases = new InMemoryPurchases();
    private final InMemoryLedger ledger = new InMemoryLedger();
    private final InMemoryRedemptions redemptions = new InMemoryRedemptions();
    private final InMemoryCatalog catalog = new InMemoryCatalog();
    private final Clock clock = Clock.fixed(CardFakes.NOW, ZoneOffset.UTC);
    private final PurchaseLines lines = new PurchaseLines(catalog);
    private final CustomerCards customerCards = new CustomerCards(cards, ledger, redemptions);
    private final InMemoryAccountDirectory accounts = new InMemoryAccountDirectory();
    private final RegisterPurchase registerPurchase =
            new RegisterPurchase(customers, purchases, ledger, lines, customerCards, accounts, clock);
    private final ChangePurchase changePurchase =
            new ChangePurchase(customers, purchases, ledger, lines, customerCards, accounts, clock);

    private final Customer bia = Customer.anonymous("Bia", CardFakes.NOW);
    private CatalogProduct uva;
    private CatalogProduct ninho;

    @BeforeEach
    void setUp() {
        customers.save(bia);
        uva = catalog.add("Dindin Uva", 300, 70, true);
        ninho = catalog.add("Dindin Ninho", 350, 100, true);
    }

    private Purchase register(Line... items) {
        return registerPurchase
                .handle(bia.id(), TODAY.minusDays(1), List.of(items))
                .purchase()
                .purchase();
    }

    private int earned() {
        return ledger.earnedBy(List.of(bia.id())).get(bia.id());
    }

    @Test
    void editingReversesTheOldStampsAndCreditsTheNewOnes() {
        var purchase = register(new Line(uva.id(), 3));
        catalog.byId.put(
                uva.id(), new CatalogProduct(uva.id(), "Dindin Uva", 400, 90, null, true, ProductColor.PINK, 300));

        var outcome = changePurchase.edit(purchase.id(), null, List.of(new Line(uva.id(), 1), new Line(ninho.id(), 2)));

        var edited = outcome.purchase().purchase();
        assertThat(edited.purchasedOn()).isEqualTo(TODAY.minusDays(1));
        assertThat(edited.items())
                .containsExactly(
                        new PurchaseItem(uva.id(), "Dindin Uva", 300, 70, 1),
                        new PurchaseItem(ninho.id(), "Dindin Ninho", 350, 100, 2));
        assertThat(ledger.entries)
                .extracting(StampEntry::kind, StampEntry::amount)
                .containsExactly(
                        tuple(StampEntry.Kind.CREDIT, 210),
                        tuple(StampEntry.Kind.REVERSAL, -210),
                        tuple(StampEntry.Kind.CREDIT, 270));
        assertThat(earned()).isEqualTo(270);
        assertThat(outcome.cards())
                .singleElement()
                .extracting(CardStamps::stamps)
                .isEqualTo(270);
    }

    @Test
    void editingCanMoveTheDayButNotIntoTheFuture() {
        var purchase = register(new Line(uva.id(), 1));

        var moved = changePurchase.edit(purchase.id(), TODAY.minusDays(5), List.of(new Line(uva.id(), 1)));

        assertThat(moved.purchase().purchase().purchasedOn()).isEqualTo(TODAY.minusDays(5));
        assertThatThrownBy(() -> changePurchase.edit(purchase.id(), TODAY.plusDays(1), List.of(new Line(uva.id(), 1))))
                .isInstanceOf(PurchaseDateInFutureException.class);
    }

    @Test
    void cancellingKeepsThePurchaseAndReversesItsStamps() {
        var first = register(new Line(ninho.id(), 9));
        register(new Line(uva.id(), 3));
        assertThat(cards.findAllByCustomerIds(List.of(bia.id()))).hasSize(2);

        var outcome = changePurchase.cancel(first.id());

        assertThat(outcome.purchase().purchase().isActive()).isFalse();
        assertThat(purchases.findById(first.id()))
                .hasValueSatisfying(stored -> assertThat(stored.isActive()).isFalse());
        assertThat(earned()).isEqualTo(210);
        assertThat(outcome.cards()).extracting(CardStamps::stamps).containsExactly(210, 0);
        assertThatThrownBy(() -> changePurchase.cancel(first.id())).isInstanceOf(PurchaseCancelledException.class);
        assertThatThrownBy(() -> changePurchase.edit(first.id(), null, List.of(new Line(uva.id(), 1))))
                .isInstanceOf(PurchaseCancelledException.class);
    }

    @Test
    void refusesChangesThatWouldLeaveANegativeBalance() {
        var purchase = register(new Line(ninho.id(), 2));
        ledger.append(new StampEntry(
                UUID.randomUUID(), bia.id(), purchase.id(), StampEntry.Kind.REVERSAL, -150, CardFakes.NOW));

        assertThatThrownBy(() -> changePurchase.cancel(purchase.id())).isInstanceOf(NegativeBalanceException.class);
        assertThatThrownBy(() -> changePurchase.edit(purchase.id(), null, List.of(new Line(uva.id(), 1))))
                .isInstanceOf(NegativeBalanceException.class);
        assertThat(purchases.findById(purchase.id())).contains(purchase);
    }

    @Test
    void refusesTakingBackStampsAlreadySpentOnRewards() {
        var purchase = register(new Line(ninho.id(), 5));
        redemptions.save(Redemption.redeem(
                bia.id(),
                UUID.randomUUID(),
                "Picolé",
                400,
                300,
                List.of(new Redemption.Balance(bia.id(), 500)),
                CardFakes.NOW));

        assertThatThrownBy(() -> changePurchase.edit(purchase.id(), null, List.of(new Line(ninho.id(), 3))))
                .isInstanceOf(NegativeBalanceException.class);
        var edited = changePurchase.edit(purchase.id(), null, List.of(new Line(ninho.id(), 4)));

        assertThat(edited.cards()).extracting(CardStamps::redeemed).containsExactly(400);
    }

    @Test
    void unknownPurchasesAreNotFound() {
        assertThatThrownBy(() -> changePurchase.cancel(UUID.randomUUID()))
                .isInstanceOf(PurchaseNotFoundException.class);
    }
}
