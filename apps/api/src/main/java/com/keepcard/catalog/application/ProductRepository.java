package com.keepcard.catalog.application;

import com.keepcard.catalog.domain.Product;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Stores products. */
public interface ProductRepository {

    /**
     * Saves a new or changed product.
     *
     * @param product the product
     */
    void save(Product product);

    /**
     * Finds a product by id.
     *
     * @param id product id
     * @return the product, if any
     */
    Optional<Product> findById(UUID id);

    /**
     * Finds a product by name, ignoring case and surrounding spaces.
     *
     * @param name a product name
     * @return the product, if any
     */
    Optional<Product> findByName(String name);

    /**
     * Lists every product, active ones first, then by name.
     *
     * @return the products
     */
    List<Product> findAll();
}
