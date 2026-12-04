package com.keepcard.card.application;

import com.keepcard.card.domain.Card;
import com.keepcard.card.domain.CardFill;
import com.keepcard.card.domain.Customer;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

/** Spreads a customer's stamps over their cards and opens the next card when one fills. */
public class CustomerCards {

    private final CardRepository cards;
    private final StampLedger ledger;

    /**
     * Creates the service.
     *
     * @param cards card storage
     * @param ledger stamp ledger
     */
    public CustomerCards(CardRepository cards, StampLedger ledger) {
        this.cards = cards;
        this.ledger = ledger;
    }

    /**
     * Opens the cards the customer's stamps need and returns every card with its stamps. Call it after changing the
     * ledger, with the customer locked.
     *
     * @param customer the customer
     * @param now issue time of new cards
     * @return the customer's cards, oldest first
     */
    public List<CardStamps> refresh(Customer customer, Instant now) {
        var owned = new ArrayList<>(oldestFirst(customer.id()));
        var earned = ledger.earnedBy(List.of(customer.id())).getOrDefault(customer.id(), 0);
        while (owned.size() < CardFill.cardsNeeded(earned)) {
            var card = Card.issue(cards.nextNumber(), customer, now);
            cards.save(card);
            owned.add(card);
        }
        return withStamps(owned, earned);
    }

    /**
     * Returns the customer's cards with their stamps, without opening new ones.
     *
     * @param customerId the customer
     * @return the cards, oldest first
     */
    public List<CardStamps> of(UUID customerId) {
        var earned = ledger.earnedBy(List.of(customerId)).getOrDefault(customerId, 0);
        return withStamps(oldestFirst(customerId), earned);
    }

    private List<Card> oldestFirst(UUID customerId) {
        return cards.findAllByCustomerIds(List.of(customerId)).stream()
                .sorted(Comparator.comparingLong(Card::number))
                .toList();
    }

    private static List<CardStamps> withStamps(List<Card> owned, int earned) {
        var fills = CardFill.spread(earned, owned.size());
        return IntStream.range(0, owned.size())
                .mapToObj(index -> new CardStamps(owned.get(index), fills.get(index)))
                .toList();
    }
}
