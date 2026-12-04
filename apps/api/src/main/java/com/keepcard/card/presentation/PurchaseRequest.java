package com.keepcard.card.presentation;

import com.keepcard.card.application.PurchaseLines.Line;
import com.keepcard.card.domain.Customer;
import com.keepcard.card.domain.Purchase;
import com.keepcard.card.domain.PurchaseItem;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Body of {@code POST /api/admin/purchases}.
 *
 * @param customerId an existing buyer, or {@code null} with {@code newCustomerName}
 * @param newCustomerName name of a new anonymous buyer, or {@code null} with {@code customerId}
 * @param newCustomerPhone optional phone of the new buyer, any format with 10 to 13 digits
 * @param purchasedOn the day of the purchase, or {@code null} for today
 * @param items products and quantities, each product once
 */
public record PurchaseRequest(
        @Nullable UUID customerId,
        @Size(max = Customer.MAX_NAME_LENGTH) @Nullable String newCustomerName,

        @Pattern(regexp = Customer.PHONE_INPUT_PATTERN) @Nullable
        String newCustomerPhone,

        @Nullable LocalDate purchasedOn,
        @NotEmpty @Size(max = Purchase.MAX_ITEMS) List<@Valid @NotNull ItemRequest> items) {

    /**
     * Checked by Bean Validation: exactly one buyer is given.
     *
     * @return {@code true} when the buyer is unambiguous
     */
    @AssertTrue(message = "Give either customerId or newCustomerName")
    public boolean isExactlyOneBuyer() {
        var hasName = newCustomerName != null && !newCustomerName.isBlank();
        return (customerId != null) != hasName;
    }

    /**
     * One product of the purchase.
     *
     * @param productId the catalog product
     * @param quantity units bought
     */
    public record ItemRequest(
            @NotNull UUID productId,
            @Min(1) @Max(PurchaseItem.MAX_QUANTITY) int quantity) {

        /**
         * Converts to a use case line.
         *
         * @return the line
         */
        public Line toLine() {
            return new Line(productId, quantity);
        }
    }

    /**
     * Converts the items to use case lines.
     *
     * @return the lines, in order
     */
    public List<Line> lines() {
        return items.stream().map(ItemRequest::toLine).toList();
    }
}
