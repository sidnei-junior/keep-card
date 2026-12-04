package com.keepcard.card.application;

import com.keepcard.card.domain.Customer;
import java.time.Clock;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.transaction.annotation.Transactional;

/** Creates the customer of a newly registered account; handling the same account again is a no-op. */
public class CreateAccountCustomer {

    private final CustomerRepository customers;
    private final Clock clock;

    /**
     * Creates the use case.
     *
     * @param customers customer storage
     * @param clock time source
     */
    public CreateAccountCustomer(CustomerRepository customers, Clock clock) {
        this.customers = customers;
        this.clock = clock;
    }

    /**
     * Creates the customer unless it already exists.
     *
     * @param accountId the new account
     * @param name name given at sign-up
     * @param phone phone digits given at sign-up, or {@code null}
     * @return the customer
     */
    @Transactional
    public Customer handle(UUID accountId, String name, @Nullable String phone) {
        return customers.findById(accountId).orElseGet(() -> {
            var customer = Customer.forAccount(accountId, name, clock.instant()).withPhone(phone);
            customers.save(customer);
            return customer;
        });
    }
}
