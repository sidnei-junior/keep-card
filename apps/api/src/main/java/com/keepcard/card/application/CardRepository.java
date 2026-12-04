package com.keepcard.card.application;

import com.keepcard.card.domain.Card;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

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

    /**
     * Finds a card by its number.
     *
     * @param number the sequential number
     * @return the card, if any
     */
    Optional<Card> findByNumber(long number);

    /**
     * Lists the cards of several customers, newest number first.
     *
     * @param customerIds the owners
     * @return the cards
     */
    List<Card> findAllByCustomerIds(Collection<UUID> customerIds);
}
