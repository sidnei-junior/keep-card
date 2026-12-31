package com.keepcard.card.application;

import com.keepcard.card.domain.Purchase;
import com.keepcard.card.domain.Purchase.Payment;
import com.keepcard.identity.AccountDirectory;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lists purchases for the admin: the latest ones of the store or every purchase of one customer, optionally only the
 * active ones with a payment status. Unchecked purchases are all listed, however old, so none is forgotten.
 */
public class ListPurchases {

    /** Purchases shown when no customer is chosen. */
    public static final int RECENT_LIMIT = 50;

    private final PurchaseRepository purchases;
    private final CustomerRepository customers;
    private final AccountDirectory accounts;

    /**
     * Creates the use case.
     *
     * @param purchases purchase storage
     * @param customers customer storage
     * @param accounts identity's account directory, for the buyers' emails
     */
    public ListPurchases(PurchaseRepository purchases, CustomerRepository customers, AccountDirectory accounts) {
        this.purchases = purchases;
        this.customers = customers;
        this.accounts = accounts;
    }

    /**
     * Lists purchases, newest first. With a payment status only active purchases come back: every unchecked one, or the
     * paid ones (the latest {@link #RECENT_LIMIT} of the store, or all of one customer).
     *
     * @param customerId one customer, or {@code null} for the store
     * @param payment a payment status, or {@code null} for every purchase, cancelled ones included
     * @return the purchases with their buyers
     */
    @Transactional(readOnly = true)
    public List<PurchaseWithCustomer> handle(@Nullable UUID customerId, @Nullable Payment payment) {
        return PurchaseWithCustomer.of(find(customerId, payment), customers, accounts);
    }

    /**
     * Lists one page of purchases, newest first, so every day of the store can be reached.
     *
     * @param filter which purchases
     * @param page the page number, starting at 1
     * @param size most purchases in the page
     * @return the purchases with their buyers and how many match in every page
     */
    @Transactional(readOnly = true)
    public Paged<PurchaseWithCustomer> page(PurchaseFilter filter, int page, int size) {
        var found = purchases.findPage(filter, page, size);
        return new Paged<>(PurchaseWithCustomer.of(found.items(), customers, accounts), found.total());
    }

    private List<Purchase> find(@Nullable UUID customerId, @Nullable Payment payment) {
        if (customerId != null) {
            return purchases.findByCustomer(customerId).stream()
                    .filter(purchase -> payment == null || (purchase.isActive() && purchase.payment() == payment))
                    .toList();
        }
        if (payment == null) {
            return purchases.findRecent(RECENT_LIMIT);
        }
        return payment == Purchase.Payment.UNCHECKED
                ? purchases.findUnchecked()
                : purchases.findRecentPaid(RECENT_LIMIT);
    }

    /**
     * Finds one purchase.
     *
     * @param id purchase id
     * @return the purchase with its buyer
     * @throws PurchaseNotFoundException when the id does not exist
     */
    @Transactional(readOnly = true)
    public PurchaseWithCustomer one(UUID id) {
        var purchase = purchases.findById(id).orElseThrow(() -> new PurchaseNotFoundException(id));
        return PurchaseWithCustomer.of(List.of(purchase), customers, accounts).getFirst();
    }
}
