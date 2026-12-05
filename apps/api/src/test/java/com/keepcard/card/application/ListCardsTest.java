package com.keepcard.card.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.keepcard.card.application.CardFakes.InMemoryAccountDirectory;
import com.keepcard.card.application.CardFakes.InMemoryCards;
import com.keepcard.card.application.CardFakes.InMemoryCustomers;
import com.keepcard.card.application.CardFakes.InMemoryLedger;
import com.keepcard.card.application.CardFakes.InMemoryRedemptions;
import com.keepcard.card.domain.Customer;
import com.keepcard.card.domain.StampEntry;
import java.time.Clock;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ListCardsTest {

    private final InMemoryCustomers customers = new InMemoryCustomers();
    private final InMemoryCards cards = new InMemoryCards();
    private final InMemoryAccountDirectory accounts = new InMemoryAccountDirectory();
    private final IssueCard issueCard =
            new IssueCard(cards, customers, accounts, Clock.fixed(CardFakes.NOW, ZoneOffset.UTC));
    private final InMemoryLedger ledger = new InMemoryLedger();
    private final InMemoryRedemptions redemptions = new InMemoryRedemptions();
    private final ListCards listCards =
            new ListCards(cards, customers, accounts, new CustomerCards(cards, ledger, redemptions));

    @Test
    void listsNewestFirstWithOwnersAndTheirEmails() {
        var accountId = UUID.randomUUID();
        var ana = Customer.forAccount(accountId, "Ana", CardFakes.NOW);
        customers.save(ana);
        accounts.emails.put(accountId, "ana@example.com");
        var bia = issueCard.toNewCustomer("Bia", null);
        issueCard.toCustomer(ana.id());
        issueCard.toCustomer(ana.id());
        accounts.queries.clear();

        var listed = listCards.handle();

        assertThat(listed).extracting(card -> card.card().number()).containsExactly(3L, 2L, 1L);
        assertThat(listed.getFirst().owner()).isEqualTo(new CustomerView(ana, "ana@example.com"));
        assertThat(listed.getLast().owner()).isEqualTo(bia.owner());
        assertThat(accounts.queries).containsExactly(List.of(accountId));
    }

    @Test
    void showsTheStampsOnEachCardOldestFirst() {
        var bia = issueCard.toNewCustomer("Bia", null).owner().customer();
        issueCard.toCustomer(bia.id());
        ledger.append(new StampEntry(
                UUID.randomUUID(), bia.id(), UUID.randomUUID(), StampEntry.Kind.CREDIT, 1200, CardFakes.NOW));

        assertThat(listCards.handle()).extracting(CardWithOwner::stamps).containsExactly(200, 1000);
    }

    @Test
    void listsNothingWithoutCards() {
        assertThat(listCards.handle()).isEmpty();
    }
}
