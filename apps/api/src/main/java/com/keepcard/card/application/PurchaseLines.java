package com.keepcard.card.application;

import com.keepcard.card.domain.PurchaseItem;
import com.keepcard.catalog.ProductCatalog;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Turns the products and quantities an admin picked into purchase items with copied catalog data. */
public class PurchaseLines {

    private final ProductCatalog catalog;

    /**
     * Creates the service.
     *
     * @param catalog the catalog's public API
     */
    public PurchaseLines(ProductCatalog catalog) {
        this.catalog = catalog;
    }

    /**
     * A product and how many units were bought.
     *
     * @param productId the catalog product
     * @param quantity units
     */
    public record Line(UUID productId, int quantity) {

        /**
         * Validates the fields.
         *
         * @param productId the catalog product
         * @param quantity units
         */
        public Line {
            Objects.requireNonNull(productId, "productId");
        }
    }

    /**
     * Prices the lines. Products already in the purchase keep the name, price and stamp value copied back then, so
     * fixing a quantity does not reprice it; any other product must exist and be active, and gets today's values.
     *
     * @param lines the products and quantities
     * @param current the purchase's items before the change; empty for a new purchase
     * @return the items, in the order of the lines
     * @throws ProductUnavailableException when a new product does not exist or is inactive
     */
    public List<PurchaseItem> price(List<Line> lines, List<PurchaseItem> current) {
        var kept = current.stream().collect(Collectors.toMap(PurchaseItem::productId, Function.identity()));
        var missing = lines.stream()
                .map(Line::productId)
                .filter(id -> !kept.containsKey(id))
                .toList();
        var products = catalog.findAllById(missing);
        return lines.stream()
                .map(line -> {
                    var copy = kept.get(line.productId());
                    if (copy != null) {
                        return new PurchaseItem(
                                copy.productId(),
                                copy.productName(),
                                copy.unitPrice(),
                                copy.stampValue(),
                                line.quantity());
                    }
                    var product = products.get(line.productId());
                    if (product == null || !product.active()) {
                        throw new ProductUnavailableException(line.productId());
                    }
                    return new PurchaseItem(
                            product.id(), product.name(), product.price(), product.stampValue(), line.quantity());
                })
                .toList();
    }
}
