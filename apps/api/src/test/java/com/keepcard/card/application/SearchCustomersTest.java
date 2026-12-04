package com.keepcard.card.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.keepcard.card.application.CardFakes.InMemoryAccountDirectory;
import com.keepcard.card.application.CardFakes.InMemoryCards;
import com.keepcard.card.application.CardFakes.InMemoryCustomers;
import com.keepcard.card.domain.Card;
import com.keepcard.card.domain.Customer;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SearchCustomersTest {

    private final InMemoryCustomers customers = new InMemoryCustomers();
    private final InMemoryAccountDirectory accounts = new InMemoryAccountDirectory();
    private final InMemoryCards cards = new InMemoryCards();
    private final SearchCustomers searchCustomers = new SearchCustomers(customers, cards, accounts);

    @Test
    void findsAnonymousAndAccountCustomersWithTheirEmails() {
        var accountId = UUID.randomUUID();
        var anaConta = Customer.forAccount(accountId, "Ana Conta", CardFakes.NOW);
        var anaBalcao = Customer.anonymous("Ana Balcão", CardFakes.NOW);
        customers.save(anaConta);
        customers.save(anaBalcao);
        customers.save(Customer.anonymous("Bia", CardFakes.NOW));
        accounts.emails.put(accountId, "ana@example.com");

        assertThat(searchCustomers.handle("ana"))
                .containsExactly(new CustomerView(anaBalcao, null), new CustomerView(anaConta, "ana@example.com"));
    }

    @Test
    void findsCustomersByTheirAccountEmail() {
        var accountId = UUID.randomUUID();
        var isabel = Customer.forAccount(accountId, "Isabel", CardFakes.NOW);
        var balcao = Customer.anonymous("Bel do balcão", CardFakes.NOW).linkTo(accountId, CardFakes.NOW);
        customers.save(isabel);
        customers.save(balcao);
        customers.save(Customer.anonymous("Outra", CardFakes.NOW));
        accounts.emails.put(accountId, "isa.souza@example.com");

        assertThat(searchCustomers.handle("SOUZA@"))
                .containsExactly(
                        new CustomerView(balcao, "isa.souza@example.com"),
                        new CustomerView(isabel, "isa.souza@example.com"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"99818", "8499818", "84998183984", "(84) 99818-3984", "3984"})
    void findsCustomersByAnyPartOfThePhone(String query) {
        var zeca = Customer.anonymous("Zeca", CardFakes.NOW).withPhone("84998183984");
        customers.save(zeca);
        customers.save(Customer.anonymous("Outro", CardFakes.NOW).withPhone("11912345678"));

        assertThat(searchCustomers.handle(query)).containsExactly(new CustomerView(zeca, null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"42", "#00042", " #42 "})
    void findsTheOwnerOfACardNumber(String query) {
        var zeca = Customer.anonymous("Zeca", CardFakes.NOW);
        customers.save(zeca);
        IntStream.range(0, 41).forEach(index -> cards.nextNumber());
        cards.save(Card.issue(cards.nextNumber(), zeca, CardFakes.NOW));

        assertThat(searchCustomers.handle(query)).containsExactly(new CustomerView(zeca, null));
        assertThat(searchCustomers.handle("#43")).isEmpty();
    }

    @Test
    void ignoresPhonesForQueriesWithFewDigits() {
        customers.save(Customer.anonymous("Zeca", CardFakes.NOW).withPhone("84998183984"));

        assertThat(searchCustomers.handle("984")).isEmpty();
    }

    @Test
    void listsACustomerFoundInSeveralWaysOnce() {
        var accountId = UUID.randomUUID();
        var ana = Customer.forAccount(accountId, "Ana", CardFakes.NOW).withPhone("84998180000");
        customers.save(ana);
        accounts.emails.put(accountId, "ana@example.com");

        assertThat(searchCustomers.handle("ana")).containsExactly(new CustomerView(ana, "ana@example.com"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void blankQueriesFindNothing(String query) {
        customers.save(Customer.anonymous("Ana", CardFakes.NOW));

        assertThat(searchCustomers.handle(query)).isEmpty();
        assertThat(accounts.queries).isEmpty();
    }

    @Test
    void returnsAtMostTheLimit() {
        IntStream.range(0, SearchCustomers.MAX_RESULTS + 5)
                .forEach(index -> customers.save(Customer.anonymous("Cliente " + index, CardFakes.NOW)));

        assertThat(searchCustomers.handle("cliente")).hasSize(SearchCustomers.MAX_RESULTS);
    }
}
