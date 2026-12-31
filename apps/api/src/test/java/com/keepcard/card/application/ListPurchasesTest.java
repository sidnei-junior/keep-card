package com.keepcard.card.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.keepcard.card.application.CardFakes.InMemoryAccountDirectory;
import com.keepcard.card.application.CardFakes.InMemoryCustomers;
import com.keepcard.card.application.CardFakes.InMemoryPurchases;
import com.keepcard.card.domain.Customer;
import com.keepcard.card.domain.Purchase;
import com.keepcard.card.domain.PurchaseItem;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class ListPurchasesTest {

    private static final LocalDate TODAY = LocalDate.parse("2026-11-30");

    private final InMemoryCustomers customers = new InMemoryCustomers();
    private final InMemoryPurchases purchases = new InMemoryPurchases();
    private final InMemoryAccountDirectory accounts = new InMemoryAccountDirectory();
    private final ListPurchases listPurchases = new ListPurchases(purchases, customers, accounts);

    private Purchase purchase(Customer buyer, LocalDate day) {
        var purchase = Purchase.register(
                buyer.id(), day, List.of(new PurchaseItem(UUID.randomUUID(), "Uva", 300, 70, 1)), CardFakes.NOW);
        purchases.save(purchase);
        return purchase;
    }

    private Purchase paid(Purchase purchase) {
        var paid = purchase.markPaid(CardFakes.NOW);
        purchases.save(paid);
        return paid;
    }

    @Test
    void listsTheStoreOrOneCustomerNewestFirstWithBuyers() {
        var accountId = UUID.randomUUID();
        var ana = Customer.forAccount(accountId, "Ana", CardFakes.NOW);
        var bia = Customer.anonymous("Bia", CardFakes.NOW);
        customers.save(ana);
        customers.save(bia);
        accounts.emails.put(accountId, "ana@example.com");
        var anaOld = purchase(ana, TODAY.minusDays(2));
        var biaToday = purchase(bia, TODAY);
        var anaToday = purchase(ana, TODAY.minusDays(1));

        assertThat(listPurchases.handle(null, null))
                .extracting(found -> found.purchase())
                .containsExactly(biaToday, anaToday, anaOld);
        assertThat(listPurchases.handle(ana.id(), null))
                .containsExactly(
                        new PurchaseWithCustomer(anaToday, new CustomerView(ana, "ana@example.com")),
                        new PurchaseWithCustomer(anaOld, new CustomerView(ana, "ana@example.com")));
        assertThat(listPurchases.one(biaToday.id()))
                .isEqualTo(new PurchaseWithCustomer(biaToday, new CustomerView(bia, null)));
    }

    @Test
    void showsOnlyTheLatestPurchasesOfTheStore() {
        var bia = Customer.anonymous("Bia", CardFakes.NOW);
        customers.save(bia);
        IntStream.range(0, ListPurchases.RECENT_LIMIT + 3).forEach(day -> purchase(bia, TODAY.minusDays(day)));

        assertThat(listPurchases.handle(null, null)).hasSize(ListPurchases.RECENT_LIMIT);
    }

    @Test
    void filtersActivePurchasesByPaymentListingEveryUncheckedOne() {
        var ana = Customer.anonymous("Ana", CardFakes.NOW);
        var bia = Customer.anonymous("Bia", CardFakes.NOW);
        customers.save(ana);
        customers.save(bia);
        var anaPaid = paid(purchase(ana, TODAY));
        var biaCancelled = purchase(bia, TODAY).cancel(CardFakes.NOW);
        purchases.save(biaCancelled);
        var biaPaidThenCancelled = paid(purchase(bia, TODAY)).cancel(CardFakes.NOW);
        purchases.save(biaPaidThenCancelled);
        IntStream.range(0, ListPurchases.RECENT_LIMIT).forEach(day -> paid(purchase(bia, TODAY.minusDays(day + 1))));
        var biaOldUnchecked = purchase(bia, TODAY.minusYears(1));
        var anaUnchecked = purchase(ana, TODAY.minusDays(3));

        assertThat(listPurchases.handle(null, Purchase.Payment.UNCHECKED))
                .extracting(PurchaseWithCustomer::purchase)
                .containsExactly(anaUnchecked, biaOldUnchecked);
        assertThat(listPurchases.handle(null, Purchase.Payment.PAID))
                .hasSize(ListPurchases.RECENT_LIMIT)
                .extracting(PurchaseWithCustomer::purchase)
                .startsWith(anaPaid)
                .allMatch(found -> found.isActive() && found.payment() == Purchase.Payment.PAID);
        assertThat(listPurchases.handle(ana.id(), Purchase.Payment.UNCHECKED))
                .extracting(PurchaseWithCustomer::purchase)
                .containsExactly(anaUnchecked);
        assertThat(listPurchases.handle(ana.id(), Purchase.Payment.PAID))
                .extracting(PurchaseWithCustomer::purchase)
                .containsExactly(anaPaid);
        assertThat(listPurchases.handle(bia.id(), Purchase.Payment.PAID)).hasSize(ListPurchases.RECENT_LIMIT);
        assertThat(listPurchases.handle(bia.id(), null))
                .extracting(PurchaseWithCustomer::purchase)
                .contains(biaCancelled, biaPaidThenCancelled);
    }

    @Test
    void pagesThroughEveryPurchaseWithItsBuyer() {
        var ana = Customer.anonymous("Ana", CardFakes.NOW);
        customers.save(ana);
        var newest = purchase(ana, TODAY);
        var middle = paid(purchase(ana, TODAY.minusDays(1)));
        var oldest = purchase(ana, TODAY.minusYears(1));
        var everything = new PurchaseFilter(null, null, null);
        var buyer = new CustomerView(ana, null);

        assertThat(listPurchases.page(everything, 1, 2))
                .isEqualTo(new Paged<>(
                        List.of(new PurchaseWithCustomer(newest, buyer), new PurchaseWithCustomer(middle, buyer)), 3));
        assertThat(listPurchases.page(everything, 2, 2))
                .isEqualTo(new Paged<>(List.of(new PurchaseWithCustomer(oldest, buyer)), 3));
        assertThat(listPurchases.page(everything, 3, 2)).isEqualTo(new Paged<>(List.of(), 3));
    }

    @Test
    void unknownPurchasesAreNotFound() {
        assertThatThrownBy(() -> listPurchases.one(UUID.randomUUID())).isInstanceOf(PurchaseNotFoundException.class);
    }
}
