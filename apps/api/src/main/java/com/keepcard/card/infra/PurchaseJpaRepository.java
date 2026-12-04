package com.keepcard.card.infra;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** Spring Data access to {@link PurchaseEntity}. */
public interface PurchaseJpaRepository extends JpaRepository<PurchaseEntity, UUID> {

    /**
     * Lists a customer's purchases, newest first.
     *
     * @param customerId the buyer
     * @return the entities
     */
    List<PurchaseEntity> findByCustomerIdOrderByPurchasedOnDescCreatedAtDesc(UUID customerId);

    /**
     * Reads a purchase's buyer without loading the purchase.
     *
     * @param id purchase id
     * @return the buyer's id, if the purchase exists
     */
    @Query("select p.customerId from PurchaseEntity p where p.id = :id")
    Optional<UUID> findCustomerIdById(UUID id);

    /**
     * Lists the latest purchases, newest first.
     *
     * @param limit most results
     * @return the entities
     */
    @Query("select p from PurchaseEntity p order by p.purchasedOn desc, p.createdAt desc")
    List<PurchaseEntity> findRecent(Limit limit);
}
