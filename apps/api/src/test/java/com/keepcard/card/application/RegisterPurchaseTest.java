package com.keepcard.card.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.keepcard.card.application.CardFakes.InMemoryAccountDirectory;
import com.keepcard.card.application.CardFakes.InMemoryCards;
import com.keepcard.card.application.CardFakes.InMemoryCatalog;
import com.keepcard.card.application.CardFakes.InMemoryCustomers;
import com.keepcard.card.application.CardFakes.InMemoryLedger;
import com.keepcard.card.application.CardFakes.InMemoryPurchases;
import com.keepcard.card.application.CardFakes.InMemoryRedemptions;
import com.keepcard.card.application.PurchaseLines.Line;
import com.keepcard.card.domain.Card;
import com.keepcard.card.domain.Customer;
import com.keepcard.card.domain.PurchaseItem;
import com.keepcard.catalog.CatalogProduct;
import com.keepcard.catalog.ProductColor;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RegisterPurchaseTest {

    private static final LocalDate TODAY = LocalDate.parse("2026-11-30");

    private final InMemoryCustomers customers = new InMemoryCustomers();
    private final InMemoryCards cards = new InMemoryCards();
    private final InMemoryPurchases purchases = new InMemoryPurchases();
    private final InMemoryLedger ledger = new InMemoryLedger();
    private final InMemoryRedemptions redemptions = new InMemoryRedemptions();
    private final InMemoryCatalog catalog = new InMemoryCatalog();
    private final RegisterPurchase registerPurchase = new RegisterPurchase(
            customers,
            purchases,
            ledger,
            new PurchaseLines(catalog),
            new CustomerCards(cards, ledger, redemptions),
            new InMemoryAccountDirectory(),
            Clock.fixed(CardFakes.NOW, ZoneOffset.UTC));

    private final Customer bia = Customer.anonymous("Bia", CardFakes.NOW);

    private Card issue(Customer owner) {
        var card = Card.issue(cards.nextNumber(), owner, CardFakes.NOW);
        cards.save(card);
        return card;
    }

    @Test
    void copiesTheCatalogCreditsTheStampsAndFillsTheOpenCard() {
        customers.save(bia);
        var card = issue(bia);
        var uva = catalog.add("Dindin Uva", 300, 70, true);
        var ninho = catalog.add("Dindin Ninho", 350, 100, true);

        var registered =
                registerPurchase.handle(bia.id(), null, List.of(new Line(uva.id(), 3), new Line(ninho.id(), 1)));

        var purchase = registered.purchase().purchase();
        assertThat(purchase.purchasedOn()).isEqualTo(TODAY);
        assertThat(purchase.items())
                .containsExactly(
                        new PurchaseItem(uva.id(), "Dindin Uva", 300, 70, 3),
                        new PurchaseItem(ninho.id(), "Dindin Ninho", 350, 100, 1));
        assertThat(purchases.byId).containsValue(purchase);
        assertThat(ledger.earnedBy(List.of(bia.id()))).containsEntry(bia.id(), 310);
        assertThat(registered.cards()).containsExactly(new CardStamps(card, 310));
        assertThat(registered.purchase().customer().customer()).isEqualTo(bia);
    }

    @Test
    void aFullCardOpensTheNextOneWithTheRest() {
        customers.save(bia);
        var first = issue(bia);
        var ninho = catalog.add("Dindin Ninho", 350, 100, true);
        var uva = catalog.add("Dindin Uva", 300, 70, true);
        registerPurchase.handle(bia.id(), null, List.of(new Line(ninho.id(), 9)));

        var registered = registerPurchase.handle(bia.id(), null, List.of(new Line(uva.id(), 3)));

        assertThat(registered.cards()).hasSize(2);
        assertThat(registered.cards().getFirst()).isEqualTo(new CardStamps(first, 1000));
        assertThat(registered.cards().get(1).stamps()).isEqualTo(110);
        assertThat(registered.cards().get(1).card().customerId()).isEqualTo(bia.id());
        assertThat(registered.cards().get(1).card().number()).isGreaterThan(first.number());
    }

    @Test
    void createsANewCustomerWithTheirFirstCard() {
        var uva = catalog.add("Dindin Uva", 300, 70, true);

        var outcome =
                registerPurchase.forNewCustomer(" Zeca ", "(84) 99818-3984", null, List.of(new Line(uva.id(), 2)));

        var buyer = outcome.purchase().customer().customer();
        assertThat(buyer.name()).isEqualTo("Zeca");
        assertThat(buyer.phone()).isEqualTo("84998183984");
        assertThat(buyer.isAnonymous()).isTrue();
        assertThat(customers.byId).containsKey(buyer.id());
        assertThat(outcome.cards())
                .singleElement()
                .extracting(CardStamps::stamps)
                .isEqualTo(140);
    }

    @Test
    void customersWithoutCardsGetOne() {
        var ana = Customer.forAccount(UUID.randomUUID(), "Ana", CardFakes.NOW);
        customers.save(ana);
        var uva = catalog.add("Dindin Uva", 300, 70, true);

        var registered = registerPurchase.handle(ana.id(), TODAY.minusDays(3), List.of(new Line(uva.id(), 1)));

        assertThat(registered.purchase().purchase().purchasedOn()).isEqualTo(TODAY.minusDays(3));
        assertThat(registered.cards())
                .singleElement()
                .extracting(CardStamps::stamps)
                .isEqualTo(70);
        assertThat(cards.findAllByCustomerIds(List.of(ana.id()))).hasSize(1);
    }

    @Test
    void rejectsFutureDaysUnknownCustomersAndUnavailableProducts() {
        customers.save(bia);
        var uva = catalog.add("Dindin Uva", 300, 70, true);
        var retired = catalog.add("Dindin Antigo", 300, 70, false);

        assertThatThrownBy(() -> registerPurchase.handle(bia.id(), TODAY.plusDays(1), List.of(new Line(uva.id(), 1))))
                .isInstanceOf(PurchaseDateInFutureException.class);
        assertThatThrownBy(() -> registerPurchase.handle(UUID.randomUUID(), null, List.of(new Line(uva.id(), 1))))
                .isInstanceOf(CustomerNotFoundException.class);
        assertThatThrownBy(() -> registerPurchase.handle(bia.id(), null, List.of(new Line(retired.id(), 1))))
                .isInstanceOf(ProductUnavailableException.class)
                .extracting(error -> ((ProductUnavailableException) error).productId())
                .isEqualTo(retired.id());
        assertThatThrownBy(() -> registerPurchase.handle(bia.id(), null, List.of(new Line(UUID.randomUUID(), 1))))
                .isInstanceOf(ProductUnavailableException.class);
        assertThat(purchases.byId).isEmpty();
        assertThat(ledger.entries).isEmpty();
    }

    @Test
    void productsAlreadyInAPurchaseKeepTheirCopiedValues() {
        var uva = catalog.add("Dindin Uva", 300, 70, true);
        var lines = new PurchaseLines(catalog);
        var copied = new PurchaseItem(uva.id(), "Dindin Uva (antigo)", 250, 50, 1);
        catalog.byId.put(
                uva.id(), new CatalogProduct(uva.id(), "Dindin Uva", 300, 70, null, false, ProductColor.PINK, 300));

        assertThat(lines.price(List.of(new Line(uva.id(), 4)), List.of(copied)))
                .containsExactly(new PurchaseItem(uva.id(), "Dindin Uva (antigo)", 250, 50, 4));
    }
}
