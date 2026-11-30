package com.keepcard.catalog.application;

import com.keepcard.catalog.domain.Product;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;

/** Lists the whole catalog for the admin, inactive products included. */
public class ListProducts {

    private final ProductRepository products;

    /**
     * Creates the use case.
     *
     * @param products product storage
     */
    public ListProducts(ProductRepository products) {
        this.products = products;
    }

    /**
     * Lists the products.
     *
     * @return active products first, then by name
     */
    @Transactional(readOnly = true)
    public List<Product> handle() {
        return products.findAll();
    }
}
