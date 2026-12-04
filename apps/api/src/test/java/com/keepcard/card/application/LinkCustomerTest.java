package com.keepcard.card.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.keepcard.card.application.CardFakes.InMemoryAccountDirectory;
import com.keepcard.card.application.CardFakes.InMemoryCustomers;
import com.keepcard.card.domain.Customer;
import java.time.Clock;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LinkCustomerTest {

    private final InMemoryCustomers customers = new InMemoryCustomers();
    private final InMemoryAccountDirectory accounts = new InMemoryAccountDirectory();
    private final LinkCustomer linkCustomer =
            new LinkCustomer(customers, accounts, Clock.fixed(CardFakes.NOW, ZoneOffset.UTC));

    @Test
    void linksAnAnonymousCustomerAndSavesIt() {
        var anonymous = Customer.anonymous("Isabel", CardFakes.NOW.minusSeconds(3600));
        customers.save(anonymous);
        var accountId = UUID.randomUUID();
        accounts.emails.put(accountId, "isabel@example.com");

        var view = linkCustomer.handle(anonymous.id(), accountId);

        var linked = anonymous.linkTo(accountId, CardFakes.NOW);
        assertThat(view).isEqualTo(new CustomerView(linked, "isabel@example.com"));
        assertThat(customers.byId).containsEntry(anonymous.id(), linked);
    }

    @Test
    void rejectsUnknownCustomers() {
        var accountId = UUID.randomUUID();
        accounts.emails.put(accountId, "isabel@example.com");

        assertThatThrownBy(() -> linkCustomer.handle(UUID.randomUUID(), accountId))
                .isInstanceOf(CustomerNotFoundException.class);
    }

    @Test
    void rejectsCustomersThatAlreadyHaveAnAccount() {
        var accountId = UUID.randomUUID();
        accounts.emails.put(accountId, "ana@example.com");
        var withAccount = Customer.forAccount(accountId, "Ana", CardFakes.NOW);
        customers.save(withAccount);

        assertThatThrownBy(() -> linkCustomer.handle(withAccount.id(), accountId))
                .isInstanceOf(CustomerAlreadyLinkedException.class);
    }

    @Test
    void rejectsUnknownAccountsAndKeepsTheCustomerAnonymous() {
        var anonymous = Customer.anonymous("Isabel", CardFakes.NOW);
        customers.save(anonymous);

        assertThatThrownBy(() -> linkCustomer.handle(anonymous.id(), UUID.randomUUID()))
                .isInstanceOf(UnknownAccountException.class);
        assertThat(customers.byId.get(anonymous.id())).isEqualTo(anonymous);
    }
}
