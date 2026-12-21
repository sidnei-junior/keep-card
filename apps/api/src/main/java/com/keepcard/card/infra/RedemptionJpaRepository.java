package com.keepcard.card.infra;

import com.keepcard.card.application.RedeemedProduct;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** Spring Data access to {@link RedemptionEntity}. */
public interface RedemptionJpaRepository extends JpaRepository<RedemptionEntity, UUID> {

    /**
     * Reads who a redemption was made for without loading it.
     *
     * @param id redemption id
     * @return the chosen customer's id, if the redemption exists
     */
    @Query("select r.customerId from RedemptionEntity r where r.id = :id")
    Optional<UUID> findCustomerIdById(UUID id);

    /**
     * Sums the stamps each customer paid in active redemptions.
     *
     * @param customerIds the customers
     * @return one total per customer that paid something
     */
    @Query("select p.customerId as customerId, sum(p.amount) as total from RedemptionEntity r join r.parts p"
            + " where r.status = com.keepcard.card.domain.Redemption.Status.ACTIVE"
            + " and p.customerId in :customerIds group by p.customerId")
    List<StampEntryJpaRepository.CustomerTotal> sumActiveByCustomer(Collection<UUID> customerIds);

    /**
     * Lists the redemptions made for any of the customers, newest first.
     *
     * @param customerIds the chosen customers
     * @return the entities
     */
    List<RedemptionEntity> findByCustomerIdInOrderByCreatedAtDesc(Collection<UUID> customerIds);

    /**
     * Lists the latest redemptions, newest first.
     *
     * @param limit most results
     * @return the entities
     */
    @Query("select r from RedemptionEntity r order by r.createdAt desc")
    List<RedemptionEntity> findRecent(Limit limit);

    /**
     * Lists the units handed out by active redemptions made in a period.
     *
     * @param from first instant, included
     * @param to last instant, excluded
     * @return one entry per redemption
     */
    @Query("select new com.keepcard.card.application.RedeemedProduct(r.createdAt, r.productId, r.productionCost)"
            + " from RedemptionEntity r where r.status = com.keepcard.card.domain.Redemption.Status.ACTIVE"
            + " and r.createdAt >= :from and r.createdAt < :to")
    List<RedeemedProduct> findActiveBetween(Instant from, Instant to);
}
