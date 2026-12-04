package com.keepcard.card.application;

import com.keepcard.card.domain.Customer;
import com.keepcard.identity.AccountDirectory;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * A customer as the admin sees it: the email comes from the identity module for customers linked to an account.
 *
 * @param customer the customer
 * @param email the linked account's email, or {@code null} while anonymous
 */
public record CustomerView(Customer customer, @Nullable String email) {

    /** Validates the fields. */
    public CustomerView {
        Objects.requireNonNull(customer, "customer");
    }

    /**
     * Adds emails to customers with one directory query.
     *
     * @param customers the customers, possibly repeated
     * @param accounts identity's account directory
     * @return one view per customer, in the same order
     */
    static List<CustomerView> of(List<Customer> customers, AccountDirectory accounts) {
        var accountIds = customers.stream()
                .map(Customer::accountId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        var emails = accounts.emailsOf(accountIds);
        return customers.stream()
                .map(customer -> {
                    var accountId = customer.accountId();
                    return new CustomerView(customer, accountId == null ? null : emails.get(accountId));
                })
                .toList();
    }
}
