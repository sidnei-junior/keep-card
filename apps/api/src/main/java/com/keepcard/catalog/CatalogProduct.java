package com.keepcard.catalog;

import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * What other modules may read about a product: enough to price a purchase, credit its stamps and redeem it.
 *
 * @param id product id
 * @param name current name
 * @param price current price in cents
 * @param stampValue whole stamps per unit, in hundredths
 * @param rewardCost whole stamps needed to redeem it, in hundredths, or {@code null} when it is not a reward
 * @param active whether it can be added to new purchases and redeemed
 * @param color label color in the admin
 * @param productionCost current cost to make one unit, in cents
 */
public record CatalogProduct(
        UUID id,
        String name,
        int price,
        int stampValue,
        @Nullable Integer rewardCost,
        boolean active,
        ProductColor color,
        int productionCost) {

    /**
     * Tells whether customers can redeem it now.
     *
     * @return {@code true} when it is active and has a reward cost
     */
    public boolean isRedeemable() {
        return active && rewardCost != null;
    }
}
