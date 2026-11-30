package com.keepcard.card.application;

import com.keepcard.card.domain.Card;
import com.keepcard.card.domain.Customer;
import java.time.Clock;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

/** Issues a card with the next number, to a customer the store already knows or to a new anonymous one. */
public class IssueCard {

    private final CardRepository cards;
    private final CustomerRepository customers;
    private final Clock clock;

    /**
     * Creates the use case.
     *
     * @param cards card storage
     * @param customers customer storage
     * @param clock time source
     */
    public IssueCard(CardRepository cards, CustomerRepository customers, Clock clock) {
        this.cards = cards;
        this.customers = customers;
        this.clock = clock;
    }

    /**
     * Issues a card to an existing customer, anonymous or with an account.
     *
     * @param customerId the owner
     * @return the card and its owner
     * @throws CustomerNotFoundException when the id does not exist
     */
    @Transactional
    public IssuedCard toCustomer(UUID customerId) {
        var customer = customers.findById(customerId).orElseThrow(() -> new CustomerNotFoundException(customerId));
        return issue(customer);
    }

    /**
     * Creates an anonymous customer and issues its first card.
     *
     * @param name the customer's name
     * @return the card and its new owner
     */
    @Transactional
    public IssuedCard toNewCustomer(String name) {
        var customer = Customer.anonymous(name, clock.instant());
        customers.save(customer);
        return issue(customer);
    }

    private IssuedCard issue(Customer customer) {
        var card = Card.issue(cards.nextNumber(), customer, clock.instant());
        cards.save(card);
        return new IssuedCard(card, customer);
    }

    /**
     * A newly issued card with its owner.
     *
     * @param card the card
     * @param customer the owner
     */
    public record IssuedCard(Card card, Customer customer) {}
}
