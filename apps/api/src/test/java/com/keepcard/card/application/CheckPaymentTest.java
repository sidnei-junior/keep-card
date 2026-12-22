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
import com.keepcard.card.domain.Customer;
import com.keepcard.card.domain.Purchase;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CheckPaymentTest {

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
    private final CheckPayment checkPayment = new CheckPayment(customers, purchases, accounts, clock);

    private final Customer bia = Customer.anonymous("Bia", CardFakes.NOW);
    private Purchase purchase;

    @BeforeEach
    void setUp() {
        customers.save(bia);
        var uva = catalog.add("Dindin Uva", 300, 70, true);
        purchase = registerPurchase
                .handle(bia.id(), TODAY, List.of(new Line(uva.id(), 2)))
                .purchase()
                .purchase();
    }

    @Test
    void newPurchasesWaitForTheMoneyToBeChecked() {
        assertThat(purchase.payment()).isEqualTo(Purchase.Payment.UNCHECKED);
        assertThat(purchase.paidAt()).isNull();
    }

    @Test
    void marksThePurchasePaidWithoutTouchingTheStamps() {
        var entriesBefore = List.copyOf(ledger.entries);

        var paid = checkPayment.pay(purchase.id());

        assertThat(paid.purchase().payment()).isEqualTo(Purchase.Payment.PAID);
        assertThat(paid.purchase().paidAt()).isEqualTo(CardFakes.NOW);
        assertThat(paid.customer().customer().name()).isEqualTo("Bia");
        assertThat(purchases.findById(purchase.id()))
                .hasValueSatisfying(stored -> assertThat(stored.payment()).isEqualTo(Purchase.Payment.PAID));
        assertThat(ledger.entries).isEqualTo(entriesBefore);
    }

    @Test
    void takesTheCheckBack() {
        checkPayment.pay(purchase.id());

        var unchecked = checkPayment.unpay(purchase.id());

        assertThat(unchecked.purchase().payment()).isEqualTo(Purchase.Payment.UNCHECKED);
        assertThat(unchecked.purchase().paidAt()).isNull();
        assertThat(purchases.findById(purchase.id()))
                .hasValueSatisfying(stored -> assertThat(stored.paidAt()).isNull());
    }

    @Test
    void refusesUnknownAndCancelledPurchases() {
        changePurchase.cancel(purchase.id());

        assertThatThrownBy(() -> checkPayment.pay(purchase.id())).isInstanceOf(PurchaseCancelledException.class);
        assertThatThrownBy(() -> checkPayment.unpay(purchase.id())).isInstanceOf(PurchaseCancelledException.class);
        assertThatThrownBy(() -> checkPayment.pay(UUID.randomUUID())).isInstanceOf(PurchaseNotFoundException.class);
    }
}
