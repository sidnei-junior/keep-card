package com.keepcard.production.presentation;

import com.keepcard.production.domain.ProductionEntry;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Body of {@code PUT /api/admin/production/{day}}: the whole day, so products left out have no entry.
 *
 * @param entries units per product, each product once
 */
public record ProductionRequest(
        @NotNull @Size(max = MAX_ENTRIES) List<@Valid @NotNull EntryRequest> entries) {

    /** Most products in one day. */
    public static final int MAX_ENTRIES = 100;

    /**
     * Checked by Bean Validation: no product appears twice.
     *
     * @return {@code true} when every product is listed once
     */
    @AssertTrue(message = "List each product once")
    public boolean isEachProductOnce() {
        return entries == null
                || entries.stream().map(EntryRequest::productId).distinct().count() == entries.size();
    }

    /**
     * Converts to the use case input.
     *
     * @return units per product
     */
    public Map<UUID, Integer> quantities() {
        return entries.stream().collect(Collectors.toMap(EntryRequest::productId, EntryRequest::quantity));
    }

    /**
     * Units of one product.
     *
     * @param productId the catalog product
     * @param quantity units made; {@code 0} removes the product from the day
     */
    public record EntryRequest(
            @NotNull UUID productId,
            @Min(0) @Max(ProductionEntry.MAX_QUANTITY) int quantity) {}
}
