package com.keepcard.card.application;

import com.keepcard.card.application.PurchaseLines.Line;
import com.keepcard.card.domain.Customer;
import com.keepcard.card.domain.Purchase;
import com.keepcard.card.domain.StampEntry;
import com.keepcard.identity.AccountDirectory;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.transaction.annotation.Transactional;

/**
 * Corrects or cancels a registered purchase. The ledger keeps the history: the old stamps are reversed and, for an
 * edit, the new ones credited. Changes that would take back stamps already spent on rewards are refused.
 */
public class ChangePurchase {

    private final CustomerRepository customers;
    private final PurchaseRepository purchases;
    private final StampLedger ledger;
    private final PurchaseLines lines;
    private final CustomerCards customerCards;
    private final AccountDirectory accounts;
    private final Clock clock;

    /**
     * Creates the use case.
     *
     * @param customers customer storage
     * @param purchases purchase storage
     * @param ledger stamp ledger
     * @param lines prices new lines from the catalog
     * @param customerCards spreads stamps and opens cards
     * @param accounts identity's account directory, for the buyer's email
     * @param clock time source
     */
    public ChangePurchase(
            CustomerRepository customers,
            PurchaseRepository purchases,
            StampLedger ledger,
            PurchaseLines lines,
            CustomerCards customerCards,
            AccountDirectory accounts,
            Clock clock) {
        this.customers = customers;
        this.purchases = purchases;
        this.ledger = ledger;
        this.lines = lines;
        this.customerCards = customerCards;
        this.accounts = accounts;
        this.clock = clock;
    }

    /**
     * Replaces the items and the day. Products already in the purchase keep their copied price and stamp value.
     *
     * @param purchaseId the purchase
     * @param purchasedOn the corrected day, or {@code null} to keep it
     * @param items the corrected products and quantities
     * @return the edited purchase and the buyer's cards
     * @throws PurchaseNotFoundException when the purchase does not exist
     * @throws PurchaseCancelledException when it was cancelled
     * @throws PurchaseDateInFutureException when the day is after today
     * @throws ProductUnavailableException when a new product does not exist or is inactive
     * @throws NegativeBalanceException when the customer would end with a negative balance
     */
    @Transactional
    public PurchaseOutcome edit(UUID purchaseId, @Nullable LocalDate purchasedOn, List<Line> items) {
        var locked = lock(purchaseId);
        var before = locked.purchase();
        var now = clock.instant();
        var day = purchasedOn == null ? before.purchasedOn() : PurchaseDays.resolve(purchasedOn, clock);
        var after = before.edit(day, lines.price(items, before.items()), now);
        return apply(locked.customer(), before, after, now);
    }

    /**
     * Cancels the purchase, keeping it in the history.
     *
     * @param purchaseId the purchase
     * @return the cancelled purchase and the buyer's cards
     * @throws PurchaseNotFoundException when the purchase does not exist
     * @throws PurchaseCancelledException when it was already cancelled
     * @throws NegativeBalanceException when the customer would end with a negative balance
     */
    @Transactional
    public PurchaseOutcome cancel(UUID purchaseId) {
        var locked = lock(purchaseId);
        var now = clock.instant();
        return apply(locked.customer(), locked.purchase(), locked.purchase().cancel(now), now);
    }

    private record Locked(Customer customer, Purchase purchase) {}

    /** Locks the buyer before loading the purchase, so a concurrent change of the same purchase is seen. */
    private Locked lock(UUID purchaseId) {
        var customerId =
                purchases.findCustomerOf(purchaseId).orElseThrow(() -> new PurchaseNotFoundException(purchaseId));
        var customer = customers.lockById(customerId).orElseThrow(() -> new CustomerNotFoundException(customerId));
        var purchase = purchases.findById(purchaseId).orElseThrow(() -> new PurchaseNotFoundException(purchaseId));
        if (!purchase.isActive()) {
            throw new PurchaseCancelledException(purchaseId);
        }
        return new Locked(customer, purchase);
    }

    private PurchaseOutcome apply(Customer customer, Purchase before, Purchase after, Instant now) {
        var credited = after.isActive() ? after.stamps() : 0;
        var balanceAfter = customerCards.earned(customer.id())
                - customerCards.redeemed(customer.id())
                - before.stamps()
                + credited;
        if (balanceAfter < 0) {
            throw new NegativeBalanceException(customer.id(), balanceAfter);
        }
        purchases.save(after);
        ledger.append(StampEntry.reversal(before, now));
        if (after.isActive()) {
            ledger.append(StampEntry.credit(after, now));
        }
        return PurchaseOutcome.of(after, customer, customerCards.refresh(customer, now), accounts);
    }
}
