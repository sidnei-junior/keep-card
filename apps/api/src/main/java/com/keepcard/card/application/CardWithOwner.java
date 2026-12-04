package com.keepcard.card.application;

import com.keepcard.card.domain.Card;

/**
 * A card, the customer who owns it and the stamps on it.
 *
 * @param card the card
 * @param owner the owner
 * @param stamps stamps on the card, in hundredths
 * @param redeemed stamps of the card spent on rewards, in hundredths
 */
public record CardWithOwner(Card card, CustomerView owner, int stamps, int redeemed) {}
