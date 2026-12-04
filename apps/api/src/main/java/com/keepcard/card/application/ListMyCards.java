package com.keepcard.card.application;

import com.keepcard.card.domain.Card;
import com.keepcard.card.domain.Customer;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lists the cards an account owns: those of its own customer and of every anonymous customer an admin linked to
 * it.
 */
public class ListMyCards {

    private final CardRepository cards;
    private final CustomerRepository customers;

    /**
     * Creates the use case.
     *
     * @param cards card storage
     * @param customers customer storage
     */
    public ListMyCards(CardRepository cards, CustomerRepository customers) {
        this.cards = cards;
        this.customers = customers;
    }

    /**
     * Lists the cards.
     *
     * @param accountId the logged-in account
     * @return the cards, newest number first; empty when the account has none
     */
    @Transactional(readOnly = true)
    public List<Card> handle(UUID accountId) {
        var customerIds = customers.findAllByAccountIds(Set.of(accountId)).stream()
                .map(Customer::id)
                .toList();
        return cards.findAllByCustomerIds(customerIds);
    }
}
