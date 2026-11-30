package com.keepcard.card.application;

import com.keepcard.card.domain.Card;
import com.keepcard.card.domain.Customer;
import com.keepcard.identity.AccountDirectory;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.springframework.transaction.annotation.Transactional;

/** Lists every card with its owner for the admin. */
public class ListCards {

    private final CardRepository cards;
    private final CustomerRepository customers;
    private final AccountDirectory accounts;

    /**
     * Creates the use case.
     *
     * @param cards card storage
     * @param customers customer storage
     * @param accounts identity's account directory, for the owners' emails
     */
    public ListCards(CardRepository cards, CustomerRepository customers, AccountDirectory accounts) {
        this.cards = cards;
        this.customers = customers;
        this.accounts = accounts;
    }

    /**
     * Lists the cards.
     *
     * @return newest number first
     */
    @Transactional(readOnly = true)
    public List<CardWithOwner> handle() {
        var allCards = cards.findAll();
        var owners = customers
                .findAllById(allCards.stream().map(Card::customerId).distinct().toList())
                .stream()
                .collect(Collectors.toMap(Customer::id, Function.identity()));
        var views = CustomerView.of(
                allCards.stream()
                        .map(card -> Objects.requireNonNull(owners.get(card.customerId()), "owner"))
                        .toList(),
                accounts);
        return IntStream.range(0, allCards.size())
                .mapToObj(index -> new CardWithOwner(allCards.get(index), views.get(index)))
                .toList();
    }
}
