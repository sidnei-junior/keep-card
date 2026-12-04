package com.keepcard.card.application;

import com.keepcard.card.domain.Customer;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lists the cards an account owns, with their stamps: those of its own customer and of every anonymous customer an
 * admin linked to it.
 */
public class ListMyCards {

    private final CardRepository cards;
    private final CustomerRepository customers;
    private final CustomerCards customerCards;

    /**
     * Creates the use case.
     *
     * @param cards card storage
     * @param customers customer storage
     * @param customerCards reads the stamps on each card
     */
    public ListMyCards(CardRepository cards, CustomerRepository customers, CustomerCards customerCards) {
        this.cards = cards;
        this.customers = customers;
        this.customerCards = customerCards;
    }

    /**
     * Lists the cards.
     *
     * @param accountId the logged-in account
     * @return the cards with their stamps, newest number first; empty when the account has none
     */
    @Transactional(readOnly = true)
    public List<CardStamps> handle(UUID accountId) {
        var customerIds = customers.findAllByAccountIds(Set.of(accountId)).stream()
                .map(Customer::id)
                .toList();
        var stamps = customerCards.stampsByCard(customerIds);
        return cards.findAllByCustomerIds(customerIds).stream()
                .map(card -> new CardStamps(card, stamps.getOrDefault(card.id(), 0)))
                .toList();
    }
}
