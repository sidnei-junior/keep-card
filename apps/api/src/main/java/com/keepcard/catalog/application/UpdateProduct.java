package com.keepcard.catalog.application;

import com.keepcard.catalog.domain.Product;
import java.time.Clock;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

/** Changes a product, including activating, deactivating and turning it into a reward or back. */
public class UpdateProduct {

    private final ProductRepository products;
    private final Clock clock;

    /**
     * Creates the use case.
     *
     * @param products product storage
     * @param clock time source
     */
    public UpdateProduct(ProductRepository products, Clock clock) {
        this.products = products;
        this.clock = clock;
    }

    /**
     * Replaces the product's details.
     *
     * @param id product id
     * @param details the new values
     * @return the changed product
     * @throws ProductNotFoundException when the id does not exist
     * @throws ProductNameTakenException when another product uses the new name
     */
    @Transactional
    public Product handle(UUID id, Product.Details details) {
        var product = products.findById(id).orElseThrow(() -> new ProductNotFoundException(id));
        var sameName = products.findByName(details.name());
        if (sameName.isPresent() && !sameName.get().id().equals(id)) {
            throw new ProductNameTakenException(details.name());
        }
        var updated = product.update(details, clock.instant());
        products.save(updated);
        return updated;
    }
}
