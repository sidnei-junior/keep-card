package com.keepcard.catalog;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Read-only view of the catalog for other modules, which keep copies of product data instead of joining tables. */
public interface ProductCatalog {

    /**
     * Looks up several products in one query, active or not.
     *
     * @param productIds product ids
     * @return product per id; ids that do not exist are left out
     */
    Map<UUID, CatalogProduct> findAllById(Collection<UUID> productIds);

    /**
     * Lists the products customers can redeem now, cheapest first.
     *
     * @return active products with a reward cost
     */
    List<CatalogProduct> findRewards();
}
