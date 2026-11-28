package com.keepcard.card.application;

import com.keepcard.card.domain.Customer;
import java.util.Optional;
import java.util.UUID;

/** Stores customers. */
public interface CustomerRepository {

    /**
     * Saves a new or changed customer.
     *
     * @param customer the customer
     */
    void save(Customer customer);

    /**
     * Finds a customer by id.
     *
     * @param id customer id
     * @return the customer, if any
     */
    Optional<Customer> findById(UUID id);
}
