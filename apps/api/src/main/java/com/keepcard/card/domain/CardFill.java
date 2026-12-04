package com.keepcard.card.domain;

import java.util.ArrayList;
import java.util.List;

/**
 * How a customer's stamps spread over their cards: the oldest card fills first, {@link Card#STAMP_CAPACITY} stamps
 * each, and the next one gets the rest. The cards are a view of the stamp ledger, so edits and cancellations simply
 * spread a different total.
 */
public final class CardFill {

    /** Stamps that fill a card, in hundredths. */
    public static final int CAPACITY_HUNDREDTHS = Card.STAMP_CAPACITY * 100;

    private CardFill() {}

    /**
     * Spreads the stamps over the cards.
     *
     * @param earned stamps the customer earned, in hundredths
     * @param cardCount the customer's cards, oldest first
     * @return stamps per card in the same order, in hundredths; the last card may hold more than its capacity when
     *     the customer needs more cards (see {@link #cardsNeeded(int)})
     */
    public static List<Integer> spread(int earned, int cardCount) {
        var fills = new ArrayList<Integer>(cardCount);
        var left = Math.max(earned, 0);
        for (var card = 0; card < cardCount; card++) {
            var isLast = card == cardCount - 1;
            var fill = isLast ? left : Math.min(left, CAPACITY_HUNDREDTHS);
            fills.add(fill);
            left -= fill;
        }
        return fills;
    }

    /**
     * How many cards a customer needs so there is always one that is not full: a full card opens the next one.
     *
     * @param earned stamps the customer earned, in hundredths
     * @return cards needed, at least one
     */
    public static int cardsNeeded(int earned) {
        return Math.max(earned, 0) / CAPACITY_HUNDREDTHS + 1;
    }
}
