package com.keepcard.card.application;

import com.keepcard.card.domain.Card;

/**
 * A card and the customer who owns it.
 *
 * @param card the card
 * @param owner the owner
 */
public record CardWithOwner(Card card, CustomerView owner) {}
