package com.keepcard.catalog.application;

import com.keepcard.catalog.domain.Product;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

/** Reads one product. */
public class GetProduct {

    private final ProductRepository products;

    /**
     * Creates the use case.
     *
     * @param products product storage
     */
    public GetProduct(ProductRepository products) {
        this.products = products;
    }

    /**
     * Finds the product.
     *
     * @param id product id
     * @return the product
     * @throws ProductNotFoundException when the id does not exist
     */
    @Transactional(readOnly = true)
    public Product handle(UUID id) {
        return products.findById(id).orElseThrow(() -> new ProductNotFoundException(id));
    }
}
