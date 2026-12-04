package com.keepcard.card.application;

import java.util.UUID;

/** Thrown when a purchase line names a product that does not exist or is inactive. */
public class ProductUnavailableException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** The product that cannot be added. */
    private final UUID productId;

    /**
     * Creates the exception.
     *
     * @param productId the product
     */
    public ProductUnavailableException(UUID productId) {
        super("Product not available for purchases: " + productId);
        this.productId = productId;
    }

    /**
     * The product that cannot be added.
     *
     * @return product id
     */
    public UUID productId() {
        return productId;
    }
}
