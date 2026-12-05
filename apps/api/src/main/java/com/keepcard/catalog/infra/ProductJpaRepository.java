package com.keepcard.catalog.infra;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** Spring Data access to {@link ProductEntity}. */
public interface ProductJpaRepository extends JpaRepository<ProductEntity, UUID> {

    /**
     * Finds a product by its lower-cased name, matching the {@code products_name_key} unique index.
     *
     * @param nameKey trimmed, lower-cased name
     * @return the product, if any
     */
    @Query("select p from ProductEntity p where lower(p.name) = :nameKey")
    Optional<ProductEntity> findByNameKey(String nameKey);

    /**
     * Lists every product, active ones first, then by name ignoring case.
     *
     * @return the products
     */
    @Query("select p from ProductEntity p order by p.active desc, lower(p.name)")
    List<ProductEntity> findAllForCatalog();

    /**
     * Lists the active products with a reward cost, cheapest first, then by name ignoring case.
     *
     * @return the rewards
     */
    @Query("select p from ProductEntity p where p.active = true and p.rewardCost is not null"
            + " order by p.rewardCost, lower(p.name)")
    List<ProductEntity> findRewards();
}
