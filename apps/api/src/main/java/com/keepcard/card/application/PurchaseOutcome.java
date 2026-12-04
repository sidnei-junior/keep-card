package com.keepcard.card.application;

import com.keepcard.card.domain.Customer;
import com.keepcard.card.domain.Purchase;
import com.keepcard.identity.AccountDirectory;
import java.util.List;
import java.util.Objects;

/**
 * A purchase after it was registered, edited or cancelled, and where the buyer's stamps are now.
 *
 * @param purchase the purchase with its buyer
 * @param cards the buyer's cards with their stamps, oldest first
 */
public record PurchaseOutcome(PurchaseWithCustomer purchase, List<CardStamps> cards) {

    /** Validates the fields. */
    public PurchaseOutcome {
        Objects.requireNonNull(purchase, "purchase");
        cards = List.copyOf(cards);
    }

    /**
     * Builds the outcome, reading the buyer's email.
     *
     * @param purchase the purchase
     * @param buyer the buyer
     * @param cards the buyer's cards
     * @param accounts identity's account directory
     * @return the outcome
     */
    static PurchaseOutcome of(Purchase purchase, Customer buyer, List<CardStamps> cards, AccountDirectory accounts) {
        var view = CustomerView.of(List.of(buyer), accounts).getFirst();
        return new PurchaseOutcome(new PurchaseWithCustomer(purchase, view), cards);
    }
}
