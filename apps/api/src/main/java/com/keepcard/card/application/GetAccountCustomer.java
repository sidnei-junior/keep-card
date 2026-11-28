package com.keepcard.card.application;

import com.keepcard.card.domain.Customer;
import java.util.Optional;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

/** Reads the customer created for an account at sign-up. */
public class GetAccountCustomer {

    private final CustomerRepository customers;

    /**
     * Creates the use case.
     *
     * @param customers customer storage
     */
    public GetAccountCustomer(CustomerRepository customers) {
        this.customers = customers;
    }

    /**
     * Finds the account's own customer.
     *
     * @param accountId account id from the token
     * @return the customer, or empty while the sign-up event is still being processed
     */
    @Transactional(readOnly = true)
    public Optional<Customer> handle(UUID accountId) {
        return customers.findById(accountId);
    }
}
