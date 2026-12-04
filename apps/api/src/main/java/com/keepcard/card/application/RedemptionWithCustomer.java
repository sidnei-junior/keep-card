package com.keepcard.card.application;

import com.keepcard.card.domain.Redemption;
import com.keepcard.identity.AccountDirectory;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * A redemption with the customer it was made for, as the admin sees it.
 *
 * @param redemption the redemption
 * @param customer the chosen customer
 */
public record RedemptionWithCustomer(Redemption redemption, CustomerView customer) {

    /** Validates the fields. */
    public RedemptionWithCustomer {
        Objects.requireNonNull(redemption, "redemption");
        Objects.requireNonNull(customer, "customer");
    }

    /**
     * Adds the customers to redemptions with one customer query and one directory query.
     *
     * @param redemptions the redemptions
     * @param customers customer storage
     * @param accounts identity's account directory
     * @return the redemptions with their customers, in the same order
     */
    static List<RedemptionWithCustomer> of(
            List<Redemption> redemptions, CustomerRepository customers, AccountDirectory accounts) {
        var ids = redemptions.stream().map(Redemption::customerId).distinct().toList();
        var views = CustomerView.of(customers.findAllById(ids), accounts).stream()
                .collect(Collectors.toMap(view -> view.customer().id(), Function.identity()));
        return redemptions.stream()
                .map(redemption -> new RedemptionWithCustomer(
                        redemption, Objects.requireNonNull(views.get(redemption.customerId()), "customer")))
                .toList();
    }
}
