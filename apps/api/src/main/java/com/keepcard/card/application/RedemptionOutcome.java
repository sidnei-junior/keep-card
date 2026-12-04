package com.keepcard.card.application;

import java.util.List;
import java.util.Objects;

/**
 * A redemption after it was made or cancelled, and where the account's stamps are now.
 *
 * @param redemption the redemption with its customer
 * @param cards the cards of every customer of the account, in the order they pay for rewards
 */
public record RedemptionOutcome(RedemptionWithCustomer redemption, List<CardStamps> cards) {

    /** Validates the fields. */
    public RedemptionOutcome {
        Objects.requireNonNull(redemption, "redemption");
        cards = List.copyOf(cards);
    }
}
