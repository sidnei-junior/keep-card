package com.keepcard.card.application;

import com.keepcard.identity.AccountDirectory;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.transaction.annotation.Transactional;

/** Lists redemptions for the admin: the latest ones of the store or those made for one customer. */
public class ListRedemptions {

    /** Redemptions shown when no customer is chosen. */
    public static final int RECENT_LIMIT = 50;

    private final RedemptionRepository redemptions;
    private final CustomerRepository customers;
    private final AccountDirectory accounts;

    /**
     * Creates the use case.
     *
     * @param redemptions redemption storage
     * @param customers customer storage
     * @param accounts identity's account directory, for the customers' emails
     */
    public ListRedemptions(RedemptionRepository redemptions, CustomerRepository customers, AccountDirectory accounts) {
        this.redemptions = redemptions;
        this.customers = customers;
        this.accounts = accounts;
    }

    /**
     * Lists redemptions, newest first, cancelled ones included.
     *
     * @param customerId one customer, or {@code null} for the latest {@link #RECENT_LIMIT} of the store
     * @return the redemptions with their customers
     */
    @Transactional(readOnly = true)
    public List<RedemptionWithCustomer> handle(@Nullable UUID customerId) {
        var found = customerId == null
                ? redemptions.findRecent(RECENT_LIMIT)
                : redemptions.findByCustomers(List.of(customerId));
        return RedemptionWithCustomer.of(found, customers, accounts);
    }
}
