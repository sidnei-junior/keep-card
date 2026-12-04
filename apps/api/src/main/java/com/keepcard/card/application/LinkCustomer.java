package com.keepcard.card.application;

import com.keepcard.identity.AccountDirectory;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

/**
 * Links an anonymous customer to an account, so its cards count for that account. The customer keeps its id and
 * cards; an account can end up with several customers.
 */
public class LinkCustomer {

    private final CustomerRepository customers;
    private final AccountDirectory accounts;
    private final Clock clock;

    /**
     * Creates the use case.
     *
     * @param customers customer storage
     * @param accounts identity's account directory, to check the account and read its email
     * @param clock time source
     */
    public LinkCustomer(CustomerRepository customers, AccountDirectory accounts, Clock clock) {
        this.customers = customers;
        this.accounts = accounts;
        this.clock = clock;
    }

    /**
     * Links the customer.
     *
     * @param customerId the anonymous customer
     * @param accountId the account
     * @return the linked customer with the account's email
     * @throws CustomerNotFoundException when the customer does not exist
     * @throws CustomerAlreadyLinkedException when the customer already has an account
     * @throws UnknownAccountException when the account does not exist
     */
    @Transactional
    public CustomerView handle(UUID customerId, UUID accountId) {
        var customer = customers.findById(customerId).orElseThrow(() -> new CustomerNotFoundException(customerId));
        if (!customer.isAnonymous()) {
            throw new CustomerAlreadyLinkedException(customerId);
        }
        var email = accounts.emailsOf(List.of(accountId)).get(accountId);
        if (email == null) {
            throw new UnknownAccountException(accountId);
        }
        var linked = customer.linkTo(accountId, clock.instant());
        customers.save(linked);
        return new CustomerView(linked, email);
    }
}
