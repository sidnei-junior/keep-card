package com.keepcard.card.application;

import com.keepcard.card.domain.Purchase;
import com.keepcard.identity.AccountDirectory;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * A purchase with its buyer as the admin sees it.
 *
 * @param purchase the purchase
 * @param customer the buyer
 */
public record PurchaseWithCustomer(Purchase purchase, CustomerView customer) {

    /** Validates the fields. */
    public PurchaseWithCustomer {
        Objects.requireNonNull(purchase, "purchase");
        Objects.requireNonNull(customer, "customer");
    }

    /**
     * Adds the buyers to purchases with one customer query and one directory query.
     *
     * @param purchases the purchases
     * @param customers customer storage
     * @param accounts identity's account directory
     * @return the purchases with their buyers, in the same order
     */
    static List<PurchaseWithCustomer> of(
            List<Purchase> purchases, CustomerRepository customers, AccountDirectory accounts) {
        var ids = purchases.stream().map(Purchase::customerId).distinct().toList();
        var views = CustomerView.of(customers.findAllById(ids), accounts).stream()
                .collect(Collectors.toMap(view -> view.customer().id(), Function.identity()));
        return purchases.stream()
                .map(purchase -> new PurchaseWithCustomer(
                        purchase, Objects.requireNonNull(views.get(purchase.customerId()), "buyer")))
                .toList();
    }
}
