package com.keepcard.card.infra;

import java.util.List;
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
     * Lists the latest purchases, newest first.
     *
     * @param limit most results
     * @return the entities
     */
    @Query("select p from PurchaseEntity p order by p.purchasedOn desc, p.createdAt desc")
    List<PurchaseEntity> findRecent(Limit limit);
}
