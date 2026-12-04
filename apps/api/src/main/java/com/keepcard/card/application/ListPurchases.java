package com.keepcard.card.application;

import com.keepcard.identity.AccountDirectory;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.transaction.annotation.Transactional;

/** Lists purchases for the admin: the latest ones of the store or every purchase of one customer. */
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
     * Lists purchases, newest first, cancelled ones included.
     *
     * @param customerId one customer, or {@code null} for the latest {@link #RECENT_LIMIT} of the store
     * @return the purchases with their buyers
     */
    @Transactional(readOnly = true)
    public List<PurchaseWithCustomer> handle(@Nullable UUID customerId) {
        var found = customerId == null ? purchases.findRecent(RECENT_LIMIT) : purchases.findByCustomer(customerId);
        return PurchaseWithCustomer.of(found, customers, accounts);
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
