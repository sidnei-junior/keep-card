package com.keepcard.card.application;

import com.keepcard.catalog.CatalogProduct;
import com.keepcard.catalog.ProductCatalog;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

/** Lists the rewards with what an account can spend: which it can take now and how many stamps the others miss. */
public class ListRewards {

    private final CustomerRepository customers;
    private final AccountStamps accountStamps;
    private final ProductCatalog catalog;

    /**
     * Creates the use case.
     *
     * @param customers customer storage
     * @param accountStamps reads the account's stamps
     * @param catalog the catalog module's public API
     */
    public ListRewards(CustomerRepository customers, AccountStamps accountStamps, ProductCatalog catalog) {
        this.customers = customers;
        this.accountStamps = accountStamps;
        this.catalog = catalog;
    }

    /**
     * Lists the rewards for the account of a customer, as the admin sees them when redeeming.
     *
     * @param customerId the customer
     * @return the account's stamps and the rewards
     * @throws CustomerNotFoundException when the customer does not exist
     * @throws CustomerNotLinkedException when the customer has no account
     */
    @Transactional(readOnly = true)
    public Rewards forCustomer(UUID customerId) {
        var customer = customers.findById(customerId).orElseThrow(() -> new CustomerNotFoundException(customerId));
        return forAccount(RedeemReward.accountOf(customer));
    }

    /**
     * Lists the rewards for an account, as its customer sees them in the app.
     *
     * @param accountId the account
     * @return the account's stamps and the rewards
     */
    @Transactional(readOnly = true)
    public Rewards forAccount(UUID accountId) {
        var available = accountStamps.of(accountId).available();
        var rewards = catalog.findRewards().stream()
                .map(product -> new Reward(
                        product, Math.max(Objects.requireNonNull(product.rewardCost(), "rewardCost") - available, 0)))
                .toList();
        return new Rewards(available, rewards);
    }

    /**
     * What an account can spend and the rewards.
     *
     * @param available stamps not spent yet, in hundredths
     * @param rewards active rewards, cheapest first
     */
    public record Rewards(int available, List<Reward> rewards) {

        /**
         * Validates the fields.
         *
         * @param available stamps not spent yet, in hundredths
         * @param rewards active rewards, cheapest first
         */
        public Rewards {
            rewards = List.copyOf(rewards);
        }
    }

    /**
     * A reward and how far the account is from it.
     *
     * @param product the reward product
     * @param missing stamps still missing, in hundredths; zero when the account can take it
     */
    public record Reward(CatalogProduct product, int missing) {

        /**
         * Validates the fields.
         *
         * @param product the reward product
         * @param missing stamps still missing, in hundredths
         */
        public Reward {
            Objects.requireNonNull(product, "product");
        }
    }
}
