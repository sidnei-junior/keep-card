package com.keepcard.card.infra;

import com.keepcard.card.application.DailySales;
import com.keepcard.card.domain.Purchase;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

/** Spring Data access to {@link PurchaseEntity}. */
public interface PurchaseJpaRepository
        extends JpaRepository<PurchaseEntity, UUID>, JpaSpecificationExecutor<PurchaseEntity> {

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

    /**
     * Lists the active purchases with one payment status, newest first.
     *
     * @param payment the payment status
     * @param limit most results
     * @return the entities
     */
    @Query("select p from PurchaseEntity p"
            + " where p.status = com.keepcard.card.domain.Purchase.Status.ACTIVE and p.payment = :payment"
            + " order by p.purchasedOn desc, p.createdAt desc")
    List<PurchaseEntity> findActiveByPayment(Purchase.Payment payment, Limit limit);

    /**
     * Sums the active purchases per day and product.
     *
     * @param from first day
     * @param to last day, included
     * @return one entry per day and product, oldest day first
     */
    @Query("select new com.keepcard.card.application.DailySales("
            + "p.purchasedOn, i.productId, sum(i.quantity), sum(i.quantity * i.unitPrice))"
            + " from PurchaseEntity p join p.items i"
            + " where p.status = com.keepcard.card.domain.Purchase.Status.ACTIVE and p.purchasedOn between :from and :to"
            + " group by p.purchasedOn, i.productId order by p.purchasedOn, i.productId")
    List<DailySales> findDailySales(LocalDate from, LocalDate to);
}
