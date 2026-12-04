package com.keepcard.card.application;

import com.keepcard.card.domain.Card;
import java.util.Objects;

/**
 * A card with the stamps it holds.
 *
 * @param card the card
 * @param stamps stamps on it, in hundredths (0 to 1000)
 */
public record CardStamps(Card card, int stamps) {

    /** Validates the fields. */
    public CardStamps {
        Objects.requireNonNull(card, "card");
    }
}
