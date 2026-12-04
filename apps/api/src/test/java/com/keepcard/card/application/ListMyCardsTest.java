package com.keepcard.card.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.keepcard.card.application.CardFakes.InMemoryCards;
import com.keepcard.card.application.CardFakes.InMemoryCustomers;
import com.keepcard.card.domain.Card;
import com.keepcard.card.domain.Customer;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ListMyCardsTest {

    private final InMemoryCards cards = new InMemoryCards();
    private final InMemoryCustomers customers = new InMemoryCustomers();
    private final ListMyCards listMyCards = new ListMyCards(cards, customers);

    @Test
    void listsOwnAndLinkedCardsNewestFirst() {
        var accountId = UUID.randomUUID();
        var own = Customer.forAccount(accountId, "Isabel", CardFakes.NOW);
        var linked = Customer.anonymous("Isabel balcão", CardFakes.NOW).linkTo(accountId, CardFakes.NOW);
        var stranger = Customer.anonymous("Outra", CardFakes.NOW);
        customers.save(own);
        customers.save(linked);
        customers.save(stranger);
        var first = issue(linked);
        issue(stranger);
        var third = issue(own);

        assertThat(listMyCards.handle(accountId)).containsExactly(third, first);
    }

    @Test
    void accountsWithoutCardsGetAnEmptyList() {
        var accountId = UUID.randomUUID();
        customers.save(Customer.forAccount(accountId, "Nova", CardFakes.NOW));

        assertThat(listMyCards.handle(accountId)).isEmpty();
        assertThat(listMyCards.handle(UUID.randomUUID())).isEmpty();
    }

    private Card issue(Customer owner) {
        var card = Card.issue(cards.nextNumber(), owner, CardFakes.NOW);
        cards.save(card);
        return card;
    }
}
