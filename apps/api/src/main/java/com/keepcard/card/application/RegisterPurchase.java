package com.keepcard.card.application;

import com.keepcard.card.application.PurchaseLines.Line;
import com.keepcard.card.domain.Customer;
import com.keepcard.card.domain.Purchase;
import com.keepcard.card.domain.StampEntry;
import com.keepcard.identity.AccountDirectory;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.transaction.annotation.Transactional;

/**
 * Registers what a customer bought: copies the catalog data into the items, credits the stamps and opens a new card
 * whenever one fills.
 */
public class RegisterPurchase {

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
     * @param lines prices the lines from the catalog
     * @param customerCards spreads stamps and opens cards
     * @param accounts identity's account directory, for the buyer's email
     * @param clock time source
     */
    public RegisterPurchase(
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
     * Registers the purchase.
     *
     * @param customerId the buyer
     * @param purchasedOn the day, or {@code null} for today
     * @param items products and quantities
     * @return the purchase and the buyer's cards
     * @throws CustomerNotFoundException when the customer does not exist
     * @throws PurchaseDateInFutureException when the day is after today
     * @throws ProductUnavailableException when a product does not exist or is inactive
     */
    @Transactional
    public PurchaseOutcome handle(UUID customerId, @Nullable LocalDate purchasedOn, List<Line> items) {
        var customer = customers.lockById(customerId).orElseThrow(() -> new CustomerNotFoundException(customerId));
        return register(customer, purchasedOn, items);
    }

    /**
     * Creates an anonymous customer and registers their first purchase in the same transaction, so a failed purchase
     * leaves no customer behind; the customer's first card opens with the stamps.
     *
     * @param name the new customer's name
     * @param phone the new customer's phone as typed, or {@code null}
     * @param purchasedOn the day, or {@code null} for today
     * @param items products and quantities
     * @return the purchase and the new customer's cards
     * @throws PurchaseDateInFutureException when the day is after today
     * @throws ProductUnavailableException when a product does not exist or is inactive
     * @throws IllegalArgumentException when the name or phone is invalid
     */
    @Transactional
    public PurchaseOutcome forNewCustomer(
            String name, @Nullable String phone, @Nullable LocalDate purchasedOn, List<Line> items) {
        var customer = Customer.anonymous(name, clock.instant()).withPhone(phone);
        customers.save(customer);
        return register(customer, purchasedOn, items);
    }

    private PurchaseOutcome register(Customer customer, @Nullable LocalDate purchasedOn, List<Line> items) {
        var now = clock.instant();
        var purchase = Purchase.register(
                customer.id(), PurchaseDays.resolve(purchasedOn, clock), lines.price(items, List.of()), now);
        purchases.save(purchase);
        ledger.append(StampEntry.credit(purchase, now));
        return PurchaseOutcome.of(purchase, customer, customerCards.refresh(customer, now), accounts);
    }
}
