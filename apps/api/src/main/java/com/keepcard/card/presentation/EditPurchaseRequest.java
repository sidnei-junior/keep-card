package com.keepcard.card.presentation;

import com.keepcard.card.application.PurchaseLines.Line;
import com.keepcard.card.domain.Purchase;
import com.keepcard.card.presentation.PurchaseRequest.ItemRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * Body of {@code PUT /api/admin/purchases/{id}}; the buyer cannot change.
 *
 * @param purchasedOn the corrected day, or {@code null} to keep it
 * @param items the corrected products and quantities, each product once
 */
public record EditPurchaseRequest(
        @Nullable LocalDate purchasedOn,
        @NotEmpty @Size(max = Purchase.MAX_ITEMS) List<@Valid @NotNull ItemRequest> items) {

    /**
     * Converts the items to use case lines.
     *
     * @return the lines, in order
     */
    public List<Line> lines() {
        return items.stream().map(ItemRequest::toLine).toList();
    }
}
