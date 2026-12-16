package com.keepcard.catalog.presentation;

import com.keepcard.catalog.ProductColor;
import com.keepcard.catalog.domain.Product;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Admin view of a product.
 *
 * @param id product id
 * @param name display name
 * @param price price in cents
 * @param stampValue whole stamps per unit, in hundredths
 * @param rewardCost reward cost in whole stamps, in hundredths, or {@code null} when it is not a reward
 * @param active whether it can be sold and redeemed
 * @param color label color in the admin
 * @param productionCost cost to make one unit, in cents
 * @param createdAt creation time
 * @param updatedAt last change time
 */
public record ProductResponse(
        UUID id,
        String name,
        int price,
        int stampValue,
        @Nullable Integer rewardCost,
        boolean active,
        ProductColor color,
        int productionCost,
        Instant createdAt,
        Instant updatedAt) {

    /**
     * Maps a domain product.
     *
     * @param product the product
     * @return the response
     */
    public static ProductResponse from(Product product) {
        var details = product.details();
        return new ProductResponse(
                product.id(),
                details.name(),
                details.price(),
                details.stampValue(),
                details.rewardCost(),
                details.active(),
                details.color(),
                details.productionCost(),
                product.createdAt(),
                product.updatedAt());
    }
}
