package com.keepcard.catalog.presentation;

import com.keepcard.catalog.domain.Product;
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
 * @param stampValue stamps per unit, in hundredths of a stamp
 * @param rewardCost reward cost in hundredths of a stamp, or {@code null} when it is not a reward
 * @param active whether it can be sold and redeemed
 */
public record ProductRequest(
        @NotBlank @Size(max = Product.MAX_NAME_LENGTH) String name,
        @NotNull @Min(0) Integer price,
        @NotNull @Min(0) Integer stampValue,
        @Min(1) @Nullable Integer rewardCost,
        @NotNull Boolean active) {

    /**
     * Converts the validated body to domain details.
     *
     * @return the details
     */
    public Product.Details toDetails() {
        return new Product.Details(name, price, stampValue, rewardCost, active);
    }
}
