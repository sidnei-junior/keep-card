package com.keepcard.catalog.presentation;

import com.keepcard.catalog.ProductColor;
import com.keepcard.catalog.domain.Product;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

/**
 * Body of {@code POST} and {@code PUT /api/admin/products}. Numbers are boxed so a missing field is rejected instead
 * of becoming zero.
 *
 * @param name display name
 * @param price price in cents
 * @param stampValue whole stamps per unit, in hundredths ({@code 100} = 1 stamp)
 * @param rewardCost reward cost in whole stamps, in hundredths, or {@code null} when it is not a reward
 * @param active whether it can be sold and redeemed
 * @param color label color in the admin
 * @param productionCost cost to make one unit, in cents
 */
public record ProductRequest(
        @NotBlank @Size(max = Product.MAX_NAME_LENGTH) String name,
        @NotNull @Min(0) Integer price,
        @NotNull @Min(0) Integer stampValue,
        @Min(1) @Nullable Integer rewardCost,
        @NotNull Boolean active,
        @NotNull ProductColor color,
        @NotNull @Min(0) Integer productionCost) {

    /**
     * Rejects fractions of a stamp.
     *
     * @return {@code true} when the stamp value and the reward cost are whole stamps or missing
     */
    @AssertTrue
    public boolean isInWholeStamps() {
        return (stampValue == null || Product.isWholeStamps(stampValue))
                && (rewardCost == null || Product.isWholeStamps(rewardCost));
    }

    /**
     * Converts the validated body to domain details.
     *
     * @return the details
     */
    public Product.Details toDetails() {
        return new Product.Details(name, price, stampValue, rewardCost, active, color, productionCost);
    }
}
