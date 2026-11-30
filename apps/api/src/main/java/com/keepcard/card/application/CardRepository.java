package com.keepcard.card.application;

import com.keepcard.card.domain.Card;
import java.util.List;

/** Stores cards and hands out their numbers. */
public interface CardRepository {

    /**
     * Reserves the next card number. Numbers are never reused, even when the transaction that reserved one rolls
     * back.
     *
     * @return a number not given to any other card
     */
    long nextNumber();

    /**
     * Saves a new card.
     *
     * @param card the card
     */
    void save(Card card);

    /**
     * Lists every card, newest number first.
     *
     * @return the cards
     */
    List<Card> findAll();
}
