package com.keepcard.card.application;

import com.keepcard.identity.AccountDirectory;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

/** Cancels a redemption, keeping it in the history and giving the stamps back to the customers that paid. */
public class CancelRedemption {

    private final CustomerRepository customers;
    private final RedemptionRepository redemptions;
    private final AccountStamps accountStamps;
    private final AccountDirectory accounts;
    private final Clock clock;

    /**
     * Creates the use case.
     *
     * @param customers customer storage
     * @param redemptions redemption storage
     * @param accountStamps reads and locks the account's stamps
     * @param accounts identity's account directory, for the customer's email
     * @param clock time source
     */
    public CancelRedemption(
            CustomerRepository customers,
            RedemptionRepository redemptions,
            AccountStamps accountStamps,
            AccountDirectory accounts,
            Clock clock) {
        this.customers = customers;
        this.redemptions = redemptions;
        this.accountStamps = accountStamps;
        this.accounts = accounts;
        this.clock = clock;
    }

    /**
     * Cancels the redemption. The account's customers are locked before it is loaded, so a concurrent cancellation of
     * the same redemption is seen.
     *
     * @param redemptionId the redemption
     * @return the cancelled redemption and the account's cards
     * @throws RedemptionNotFoundException when the redemption does not exist
     * @throws RedemptionCancelledException when it was already cancelled
     */
    @Transactional
    public RedemptionOutcome handle(UUID redemptionId) {
        var customerId = redemptions
                .findCustomerOf(redemptionId)
                .orElseThrow(() -> new RedemptionNotFoundException(redemptionId));
        var customer = customers.findById(customerId).orElseThrow(() -> new CustomerNotFoundException(customerId));
        var accountId = RedeemReward.accountOf(customer);
        accountStamps.lock(accountId);
        var redemption =
                redemptions.findById(redemptionId).orElseThrow(() -> new RedemptionNotFoundException(redemptionId));
        if (!redemption.isActive()) {
            throw new RedemptionCancelledException(redemptionId);
        }
        var cancelled = redemption.cancel(clock.instant());
        redemptions.save(cancelled);
        var view = CustomerView.of(List.of(customer), accounts).getFirst();
        return new RedemptionOutcome(
                new RedemptionWithCustomer(cancelled, view),
                accountStamps.of(accountId).cards());
    }
}
