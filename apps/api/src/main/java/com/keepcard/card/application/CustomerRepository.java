package com.keepcard.card.application;

import com.keepcard.card.domain.Customer;
import java.util.Collection;
import java.util.List;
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

    /**
     * Finds a customer and locks it until the transaction ends, so concurrent stamp changes for the same customer
     * run one after the other and never open the same card twice.
     *
     * @param id customer id
     * @return the customer, if any
     */
    Optional<Customer> lockById(UUID id);

    /**
     * Finds several customers in one query.
     *
     * @param ids customer ids
     * @return the customers that exist, in no particular order
     */
    List<Customer> findAllById(Collection<UUID> ids);

    /**
     * Finds customers whose name contains the query, ignoring case, in alphabetical order.
     *
     * @param query part of the name, taken literally
     * @param limit most results
     * @return the customers
     */
    List<Customer> searchByName(String query, int limit);

    /**
     * Finds customers whose phone contains the digits.
     *
     * @param digits part of the phone, digits only
     * @param limit most results
     * @return the customers
     */
    List<Customer> searchByPhone(String digits, int limit);

    /**
     * Finds the customers linked to any of the accounts.
     *
     * @param accountIds account ids
     * @return the customers, in no particular order
     */
    List<Customer> findAllByAccountIds(Collection<UUID> accountIds);
}
