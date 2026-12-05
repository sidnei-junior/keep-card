package com.keepcard.card.application;

import com.keepcard.card.domain.Card;
import java.util.Objects;

/**
 * A card with the stamps it holds and how many of them were spent on rewards.
 *
 * @param card the card
 * @param stamps stamps on it, in hundredths (0 to 1000)
 * @param redeemed stamps of this card spent on rewards, in hundredths (0 to {@code stamps})
 */
public record CardStamps(Card card, int stamps, int redeemed) {

    /** Validates the fields. */
    public CardStamps {
        Objects.requireNonNull(card, "card");
    }

    /**
     * A card none of whose stamps were redeemed.
     *
     * @param card the card
     * @param stamps stamps on it, in hundredths
     */
    public CardStamps(Card card, int stamps) {
        this(card, stamps, 0);
    }
}
