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

/** Lists every card with its owner and stamps for the admin. */
public class ListCards {

    private final CardRepository cards;
    private final CustomerRepository customers;
    private final AccountDirectory accounts;
    private final CustomerCards customerCards;

    /**
     * Creates the use case.
     *
     * @param cards card storage
     * @param customers customer storage
     * @param accounts identity's account directory, for the owners' emails
     * @param customerCards reads the stamps on each card
     */
    public ListCards(
            CardRepository cards,
            CustomerRepository customers,
            AccountDirectory accounts,
            CustomerCards customerCards) {
        this.cards = cards;
        this.customers = customers;
        this.accounts = accounts;
        this.customerCards = customerCards;
    }

    /**
     * Lists the cards.
     *
     * @return newest number first
     */
    @Transactional(readOnly = true)
    public List<CardWithOwner> handle() {
        var allCards = cards.findAll();
        var ownerIds = allCards.stream().map(Card::customerId).distinct().toList();
        var stamps = customerCards.stampsByCard(ownerIds);
        var owners =
                customers.findAllById(ownerIds).stream().collect(Collectors.toMap(Customer::id, Function.identity()));
        var views = CustomerView.of(
                allCards.stream()
                        .map(card -> Objects.requireNonNull(owners.get(card.customerId()), "owner"))
                        .toList(),
                accounts);
        return IntStream.range(0, allCards.size())
                .mapToObj(index -> {
                    var card = allCards.get(index);
                    var stamped = stamps.getOrDefault(card.id(), new CardStamps(card, 0));
                    return new CardWithOwner(card, views.get(index), stamped.stamps(), stamped.redeemed());
                })
                .toList();
    }
}
