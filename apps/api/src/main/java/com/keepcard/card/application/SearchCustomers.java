package com.keepcard.card.application;

import com.keepcard.card.domain.Customer;
import com.keepcard.identity.AccountDirectory;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.Stream;
import org.springframework.transaction.annotation.Transactional;

/**
 * Finds customers by name, account email or phone, so the admin can issue a card to or link someone the store
 * already knows.
 */
public class SearchCustomers {

    /** Most customers returned; the admin refines the query instead of scrolling. */
    public static final int MAX_RESULTS = 20;

    /** Fewest digits that search phones, so a stray digit in a name does not match every phone. */
    public static final int MIN_PHONE_DIGITS = 4;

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
     * @param query part of the name, of the account email or of the phone ({@code 99818}, {@code (84) 9981});
     *     blank finds nothing
     * @return up to {@link #MAX_RESULTS} customers in alphabetical order
     */
    @Transactional(readOnly = true)
    public List<CustomerView> handle(String query) {
        if (query.isBlank()) {
            return List.of();
        }
        var byName = customers.searchByName(query, MAX_RESULTS);
        var byEmail = customers.findAllByAccountIds(accounts.searchByEmail(query, MAX_RESULTS));
        var digits = query.replaceAll("\\D", "");
        var byPhone = digits.length() >= MIN_PHONE_DIGITS
                ? customers.searchByPhone(digits, MAX_RESULTS)
                : List.<Customer>of();
        var unique = new LinkedHashMap<UUID, Customer>();
        Stream.of(byName, byEmail, byPhone).flatMap(List::stream).forEach(c -> unique.putIfAbsent(c.id(), c));
        var found = unique.values().stream()
                .sorted(Comparator.comparing((Customer c) -> c.name().toLowerCase(Locale.ROOT)))
                .limit(MAX_RESULTS)
                .toList();
        return CustomerView.of(found, accounts);
    }
}
