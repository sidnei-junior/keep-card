package com.keepcard.catalog.application;

/** Thrown when another product already uses the name, ignoring case. */
public class ProductNameTakenException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param name the name in use
     */
    public ProductNameTakenException(String name) {
        super("Product name already in use: " + name);
    }
}
