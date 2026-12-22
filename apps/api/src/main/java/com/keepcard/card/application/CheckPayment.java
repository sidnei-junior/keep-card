package com.keepcard.card.application;

import com.keepcard.card.domain.Purchase;
import com.keepcard.identity.AccountDirectory;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.function.BiFunction;
import org.springframework.transaction.annotation.Transactional;

/** Marks a purchase as paid once an admin checked the money, or takes that check back. Stamps never change. */
public class CheckPayment {

    private final CustomerRepository customers;
    private final PurchaseRepository purchases;
    private final AccountDirectory accounts;
    private final Clock clock;

    /**
     * Creates the use case.
     *
     * @param customers customer storage
     * @param purchases purchase storage
     * @param accounts identity's account directory, for the buyer's email
     * @param clock time source
     */
    public CheckPayment(
            CustomerRepository customers, PurchaseRepository purchases, AccountDirectory accounts, Clock clock) {
        this.customers = customers;
        this.purchases = purchases;
        this.accounts = accounts;
        this.clock = clock;
    }

    /**
     * Checks the purchase as paid; a paid purchase keeps the time it was first checked.
     *
     * @param purchaseId the purchase
     * @return the paid purchase with its buyer
     * @throws PurchaseNotFoundException when the purchase does not exist
     * @throws PurchaseCancelledException when it was cancelled
     */
    @Transactional
    public PurchaseWithCustomer pay(UUID purchaseId) {
        return change(purchaseId, Purchase::markPaid);
    }

    /**
     * Takes the payment check back, for a purchase marked paid by mistake.
     *
     * @param purchaseId the purchase
     * @return the unchecked purchase with its buyer
     * @throws PurchaseNotFoundException when the purchase does not exist
     * @throws PurchaseCancelledException when it was cancelled
     */
    @Transactional
    public PurchaseWithCustomer unpay(UUID purchaseId) {
        return change(purchaseId, Purchase::markUnpaid);
    }

    /** Locks the buyer first, like an edit, so a concurrent edit cannot overwrite the check. */
    private PurchaseWithCustomer change(UUID purchaseId, BiFunction<Purchase, Instant, Purchase> transition) {
        var customerId =
                purchases.findCustomerOf(purchaseId).orElseThrow(() -> new PurchaseNotFoundException(purchaseId));
        var customer = customers.lockById(customerId).orElseThrow(() -> new CustomerNotFoundException(customerId));
        var purchase = purchases.findById(purchaseId).orElseThrow(() -> new PurchaseNotFoundException(purchaseId));
        if (!purchase.isActive()) {
            throw new PurchaseCancelledException(purchaseId);
        }
        var changed = transition.apply(purchase, clock.instant());
        if (!changed.equals(purchase)) {
            purchases.save(changed);
        }
        return new PurchaseWithCustomer(
                changed, CustomerView.of(List.of(customer), accounts).getFirst());
    }
}
