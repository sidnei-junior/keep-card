package com.keepcard.card.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.keepcard.card.application.CardFakes.InMemoryCards;
import com.keepcard.card.application.CardFakes.InMemoryCustomers;
import com.keepcard.card.domain.Customer;
import java.time.Clock;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class IssueCardTest {

    private final InMemoryCustomers customers = new InMemoryCustomers();
    private final InMemoryCards cards = new InMemoryCards();
    private final IssueCard issueCard = new IssueCard(cards, customers, Clock.fixed(CardFakes.NOW, ZoneOffset.UTC));

    @Test
    void issuesToANewAnonymousCustomer() {
        var issued = issueCard.toNewCustomer("  Bia ");

        assertThat(issued.customer().name()).isEqualTo("Bia");
        assertThat(issued.customer().isAnonymous()).isTrue();
        assertThat(customers.findById(issued.customer().id())).contains(issued.customer());
        assertThat(issued.card().number()).isEqualTo(1);
        assertThat(issued.card().customerId()).isEqualTo(issued.customer().id());
        assertThat(issued.card().issuedAt()).isEqualTo(CardFakes.NOW);
        assertThat(cards.findAll()).containsExactly(issued.card());
    }

    @Test
    void issuesMoreCardsToAnExistingCustomerWithTheNextNumbers() {
        var ana = Customer.forAccount(UUID.randomUUID(), "Ana", CardFakes.NOW);
        customers.save(ana);

        var first = issueCard.toCustomer(ana.id());
        var second = issueCard.toCustomer(ana.id());

        assertThat(first.customer()).isEqualTo(ana);
        assertThat(cards.findAll()).extracting(card -> card.number()).containsExactly(2L, 1L);
        assertThat(second.card().customerId()).isEqualTo(ana.id());
        assertThat(customers.byId).hasSize(1);
    }

    @Test
    void rejectsUnknownCustomers() {
        var id = UUID.randomUUID();

        assertThatThrownBy(() -> issueCard.toCustomer(id)).isInstanceOf(CustomerNotFoundException.class);
        assertThat(cards.byId).isEmpty();
    }
}
