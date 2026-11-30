package com.keepcard.catalog.application;

import com.keepcard.catalog.domain.Product;
import java.time.Clock;
import org.springframework.transaction.annotation.Transactional;

/** Adds a product to the catalog. */
public class CreateProduct {

    private final ProductRepository products;
    private final Clock clock;

    /**
     * Creates the use case.
     *
     * @param products product storage
     * @param clock time source
     */
    public CreateProduct(ProductRepository products, Clock clock) {
        this.products = products;
        this.clock = clock;
    }

    /**
     * Creates the product.
     *
     * @param details what the admin entered
     * @return the new product
     * @throws ProductNameTakenException when another product uses the name
     */
    @Transactional
    public Product handle(Product.Details details) {
        if (products.findByName(details.name()).isPresent()) {
            throw new ProductNameTakenException(details.name());
        }
        var product = Product.create(details, clock.instant());
        products.save(product);
        return product;
    }
}
