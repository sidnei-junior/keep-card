package com.keepcard.card.application;

import com.keepcard.card.domain.Customer;
import com.keepcard.card.domain.InsufficientStampsException;
import com.keepcard.card.domain.Redemption;
import com.keepcard.catalog.CatalogProduct;
import com.keepcard.catalog.ProductCatalog;
import com.keepcard.identity.AccountDirectory;
import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

/**
 * Hands a reward to a customer linked to an account, paying with the stamps of every customer of that account, oldest
 * card first. Fractions of a stamp count, so a reward costing 10 leaves 0.5 from 10.5.
 */
public class RedeemReward {

    private final CustomerRepository customers;
    private final RedemptionRepository redemptions;
    private final AccountStamps accountStamps;
    private final ProductCatalog catalog;
    private final AccountDirectory accounts;
    private final Clock clock;

    /**
     * Creates the use case.
     *
     * @param customers customer storage
     * @param redemptions redemption storage
     * @param accountStamps reads and locks the account's stamps
     * @param catalog the catalog module's public API, for the reward and production costs
     * @param accounts identity's account directory, for the customer's email
     * @param clock time source
     */
    public RedeemReward(
            CustomerRepository customers,
            RedemptionRepository redemptions,
            AccountStamps accountStamps,
            ProductCatalog catalog,
            AccountDirectory accounts,
            Clock clock) {
        this.customers = customers;
        this.redemptions = redemptions;
        this.accountStamps = accountStamps;
        this.catalog = catalog;
        this.accounts = accounts;
        this.clock = clock;
    }

    /**
     * Redeems the reward.
     *
     * @param customerId the customer, linked to an account
     * @param productId the reward product
     * @return the redemption and the account's cards
     * @throws CustomerNotFoundException when the customer does not exist
     * @throws CustomerNotLinkedException when the customer has no account
     * @throws RewardUnavailableException when the product does not exist, is inactive or is not a reward
     * @throws InsufficientStampsException when the account does not have enough stamps
     */
    @Transactional
    public RedemptionOutcome handle(UUID customerId, UUID productId) {
        var customer = customers.findById(customerId).orElseThrow(() -> new CustomerNotFoundException(customerId));
        var accountId = accountOf(customer);
        var stamps = accountStamps.lock(accountId);
        var reward = reward(productId);
        var redemption = Redemption.redeem(
                customerId,
                productId,
                reward.name(),
                Objects.requireNonNull(reward.rewardCost(), "rewardCost"),
                reward.productionCost(),
                stamps.balances(),
                clock.instant());
        redemptions.save(redemption);
        var view = CustomerView.of(List.of(customer), accounts).getFirst();
        return new RedemptionOutcome(
                new RedemptionWithCustomer(redemption, view),
                accountStamps.of(accountId).cards());
    }

    private CatalogProduct reward(UUID productId) {
        var product = catalog.findAllById(List.of(productId)).get(productId);
        if (product == null || !product.isRedeemable()) {
            throw new RewardUnavailableException(productId);
        }
        return product;
    }

    static UUID accountOf(Customer customer) {
        var accountId = customer.accountId();
        if (accountId == null) {
            throw new CustomerNotLinkedException(customer.id());
        }
        return accountId;
    }
}
