package com.keepcard.card.presentation;

import com.keepcard.card.application.RedemptionOutcome;
import com.keepcard.card.application.RedemptionWithCustomer;
import com.keepcard.card.domain.Redemption;
import com.keepcard.card.presentation.CardResponse.Owner;
import com.keepcard.card.presentation.PurchaseResponse.CardState;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Admin view of a redemption.
 *
 * @param id redemption id
 * @param customer the customer it was made for
 * @param productId the reward product
 * @param productName the product's name when redeemed
 * @param cost stamps paid, in hundredths
 * @param productionCost what the reward cost the store to make, in cents
 * @param status whether it still counts
 * @param createdAt when it was redeemed
 * @param updatedAt last change
 */
public record RedemptionResponse(
        UUID id,
        Owner customer,
        UUID productId,
        String productName,
        int cost,
        int productionCost,
        Redemption.Status status,
        Instant createdAt,
        Instant updatedAt) {

    /**
     * Body returned when a reward is redeemed or a redemption cancelled.
     *
     * @param redemption the redemption
     * @param cards the account's cards, in the order they pay for rewards
     */
    public record Outcome(RedemptionResponse redemption, List<CardState> cards) {}

    /**
     * Maps a redemption with its customer.
     *
     * @param found the redemption
     * @return the response
     */
    public static RedemptionResponse from(RedemptionWithCustomer found) {
        var redemption = found.redemption();
        return new RedemptionResponse(
                redemption.id(),
                Owner.from(found.customer()),
                redemption.productId(),
                redemption.productName(),
                redemption.cost(),
                redemption.productionCost(),
                redemption.status(),
                redemption.createdAt(),
                redemption.updatedAt());
    }

    /**
     * Maps a redemption or cancellation.
     *
     * @param outcome the redemption and the account's cards
     * @return the body
     */
    public static Outcome from(RedemptionOutcome outcome) {
        return new Outcome(
                from(outcome.redemption()),
                outcome.cards().stream().map(CardState::from).toList());
    }
}
