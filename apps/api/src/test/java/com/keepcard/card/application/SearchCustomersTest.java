package com.keepcard.card.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.keepcard.card.application.CardFakes.InMemoryAccountDirectory;
import com.keepcard.card.application.CardFakes.InMemoryCustomers;
import com.keepcard.card.domain.Customer;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SearchCustomersTest {

    private final InMemoryCustomers customers = new InMemoryCustomers();
    private final InMemoryAccountDirectory accounts = new InMemoryAccountDirectory();
    private final SearchCustomers searchCustomers = new SearchCustomers(customers, accounts);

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
