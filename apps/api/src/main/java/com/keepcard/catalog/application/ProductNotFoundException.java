package com.keepcard.catalog.application;

import java.util.UUID;

/** Thrown when a product id does not exist. */
public class ProductNotFoundException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param id the unknown id
     */
    public ProductNotFoundException(UUID id) {
        super("Product not found: " + id);
    }
}
