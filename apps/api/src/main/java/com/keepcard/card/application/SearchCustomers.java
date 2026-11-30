package com.keepcard.card.application;

import com.keepcard.identity.AccountDirectory;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;

/** Finds customers by name so the admin can issue a card to someone the store already knows. */
public class SearchCustomers {

    /** Most customers returned; the admin refines the query instead of scrolling. */
    public static final int MAX_RESULTS = 20;

    private final CustomerRepository customers;
    private final AccountDirectory accounts;

    /**
     * Creates the use case.
     *
     * @param customers customer storage
     * @param accounts identity's account directory, for the emails
     */
    public SearchCustomers(CustomerRepository customers, AccountDirectory accounts) {
        this.customers = customers;
        this.accounts = accounts;
    }

    /**
     * Searches anonymous customers and customers with an account.
     *
     * @param query part of the name; blank finds nothing
     * @return up to {@link #MAX_RESULTS} customers in alphabetical order
     */
    @Transactional(readOnly = true)
    public List<CustomerView> handle(String query) {
        if (query.isBlank()) {
            return List.of();
        }
        return CustomerView.of(customers.searchByName(query, MAX_RESULTS), accounts);
    }
}
