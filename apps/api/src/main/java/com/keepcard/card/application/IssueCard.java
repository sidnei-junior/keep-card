package com.keepcard.card.application;

import com.keepcard.card.domain.Card;
import com.keepcard.card.domain.Customer;
import com.keepcard.identity.AccountDirectory;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.transaction.annotation.Transactional;

/**
 * Issues a card with the next number, to a customer the store already knows or to a new anonymous one. A new card
 * starts empty: the customer's older cards always have room for the stamps they already earned.
 */
public class IssueCard {

    private final CardRepository cards;
    private final CustomerRepository customers;
    private final AccountDirectory accounts;
    private final Clock clock;

    /**
     * Creates the use case.
     *
     * @param cards card storage
     * @param customers customer storage
     * @param accounts identity's account directory, for the owner's email
     * @param clock time source
     */
    public IssueCard(CardRepository cards, CustomerRepository customers, AccountDirectory accounts, Clock clock) {
        this.cards = cards;
        this.customers = customers;
        this.accounts = accounts;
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
    public CardWithOwner toCustomer(UUID customerId) {
        var customer = customers.findById(customerId).orElseThrow(() -> new CustomerNotFoundException(customerId));
        return issue(customer);
    }

    /**
     * Creates an anonymous customer and issues its first card.
     *
     * @param name the customer's name
     * @param phone the customer's phone as typed, or {@code null}
     * @return the card and its new owner
     * @throws IllegalArgumentException when the phone does not have 10 to 13 digits
     */
    @Transactional
    public CardWithOwner toNewCustomer(String name, @Nullable String phone) {
        var customer = Customer.anonymous(name, clock.instant()).withPhone(phone);
        customers.save(customer);
        return issue(customer);
    }

    private CardWithOwner issue(Customer customer) {
        var card = Card.issue(cards.nextNumber(), customer, clock.instant());
        cards.save(card);
        return new CardWithOwner(
                card, CustomerView.of(List.of(customer), accounts).getFirst(), 0, 0);
    }
}
