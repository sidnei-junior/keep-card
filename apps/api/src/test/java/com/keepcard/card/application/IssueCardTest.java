package com.keepcard.card.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.keepcard.card.application.CardFakes.InMemoryAccountDirectory;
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
    private final InMemoryAccountDirectory accounts = new InMemoryAccountDirectory();
    private final IssueCard issueCard =
            new IssueCard(cards, customers, accounts, Clock.fixed(CardFakes.NOW, ZoneOffset.UTC));

    @Test
    void issuesToANewAnonymousCustomer() {
        var issued = issueCard.toNewCustomer("  Bia ", null);

        assertThat(issued.owner().customer().name()).isEqualTo("Bia");
        assertThat(issued.owner().customer().isAnonymous()).isTrue();
        assertThat(issued.owner().email()).isNull();
        assertThat(customers.findById(issued.owner().customer().id()))
                .contains(issued.owner().customer());
        assertThat(issued.card().number()).isEqualTo(1);
        assertThat(issued.card().customerId())
                .isEqualTo(issued.owner().customer().id());
        assertThat(issued.card().issuedAt()).isEqualTo(CardFakes.NOW);
        assertThat(cards.findAll()).containsExactly(issued.card());
    }

    @Test
    void issuesMoreCardsToAnExistingCustomerWithTheNextNumbers() {
        var accountId = UUID.randomUUID();
        var ana = Customer.forAccount(accountId, "Ana", CardFakes.NOW);
        customers.save(ana);
        accounts.emails.put(accountId, "ana@example.com");

        var first = issueCard.toCustomer(ana.id());
        var second = issueCard.toCustomer(ana.id());

        assertThat(first.owner()).isEqualTo(new CustomerView(ana, "ana@example.com"));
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
