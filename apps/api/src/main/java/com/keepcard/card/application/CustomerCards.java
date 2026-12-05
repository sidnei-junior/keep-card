package com.keepcard.card.application;

import com.keepcard.card.domain.Card;
import com.keepcard.card.domain.CardFill;
import com.keepcard.card.domain.Customer;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Spreads a customer's stamps over their cards and opens the next card when one fills. Redeemed stamps spread the
 * same way, oldest card first, so a card never shows more redeemed stamps than it holds.
 */
public class CustomerCards {

    private final CardRepository cards;
    private final StampLedger ledger;
    private final RedemptionRepository redemptions;

    /**
     * Creates the service.
     *
     * @param cards card storage
     * @param ledger stamp ledger
     * @param redemptions redemption storage, for the stamps already spent
     */
    public CustomerCards(CardRepository cards, StampLedger ledger, RedemptionRepository redemptions) {
        this.cards = cards;
        this.ledger = ledger;
        this.redemptions = redemptions;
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
        var earned = earned(customer.id());
        while (owned.size() < CardFill.cardsNeeded(earned)) {
            var card = Card.issue(cards.nextNumber(), customer, now);
            cards.save(card);
            owned.add(card);
        }
        return withStamps(owned, earned, redeemed(customer.id()));
    }

    /**
     * Returns the customer's cards with their stamps, without opening new ones.
     *
     * @param customerId the customer
     * @return the cards, oldest first
     */
    public List<CardStamps> of(UUID customerId) {
        return withStamps(oldestFirst(customerId), earned(customerId), redeemed(customerId));
    }

    /**
     * Stamps the customer earned, credits minus reversals.
     *
     * @param customerId the customer
     * @return stamps in hundredths
     */
    public int earned(UUID customerId) {
        return ledger.earnedBy(List.of(customerId)).getOrDefault(customerId, 0);
    }

    /**
     * Stamps the customer spent on rewards that were not cancelled.
     *
     * @param customerId the customer
     * @return stamps in hundredths
     */
    public int redeemed(UUID customerId) {
        return redemptions.redeemedBy(List.of(customerId)).getOrDefault(customerId, 0);
    }

    /**
     * Reads the stamps on cards of any customers with one query per table.
     *
     * @param customerIds the owners
     * @return stamps per card id, for every card of those customers
     */
    public Map<UUID, CardStamps> stampsByCard(Collection<UUID> customerIds) {
        if (customerIds.isEmpty()) {
            return Map.of();
        }
        var earned = ledger.earnedBy(customerIds);
        var redeemed = redemptions.redeemedBy(customerIds);
        var byCustomer =
                cards.findAllByCustomerIds(customerIds).stream().collect(Collectors.groupingBy(Card::customerId));
        var stamps = new HashMap<UUID, CardStamps>();
        byCustomer.forEach((customerId, owned) -> {
            var sorted = owned.stream()
                    .sorted(Comparator.comparingLong(Card::number))
                    .toList();
            withStamps(sorted, earned.getOrDefault(customerId, 0), redeemed.getOrDefault(customerId, 0))
                    .forEach(card -> stamps.put(card.card().id(), card));
        });
        return stamps;
    }

    private List<Card> oldestFirst(UUID customerId) {
        return cards.findAllByCustomerIds(List.of(customerId)).stream()
                .sorted(Comparator.comparingLong(Card::number))
                .toList();
    }

    private static List<CardStamps> withStamps(List<Card> owned, int earned, int redeemed) {
        var fills = CardFill.spread(earned, owned.size());
        var spent = CardFill.spread(Math.min(redeemed, earned), owned.size());
        return IntStream.range(0, owned.size())
                .mapToObj(index -> new CardStamps(owned.get(index), fills.get(index), spent.get(index)))
                .toList();
    }
}
