package com.keepcard.production.application;

import java.util.UUID;

/** Thrown when production names a product the catalog does not have. */
public class UnknownProductException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final UUID productId;

    /**
     * Creates the exception.
     *
     * @param productId the unknown product
     */
    public UnknownProductException(UUID productId) {
        super("Unknown product: " + productId);
        this.productId = productId;
    }

    /**
     * The product that does not exist.
     *
     * @return its id
     */
    public UUID productId() {
        return productId;
    }
}
