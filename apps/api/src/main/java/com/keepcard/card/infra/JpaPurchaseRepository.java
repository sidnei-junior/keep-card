package com.keepcard.card.infra;

import com.keepcard.card.application.DailySales;
import com.keepcard.card.application.PurchaseRepository;
import com.keepcard.card.domain.Purchase;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Repository;

/** {@link PurchaseRepository} backed by PostgreSQL through JPA. */
@Repository
public class JpaPurchaseRepository implements PurchaseRepository {

    private final PurchaseJpaRepository jpa;

    /**
     * Creates the repository.
     *
     * @param jpa Spring Data repository
     */
    public JpaPurchaseRepository(PurchaseJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public void save(Purchase purchase) {
        jpa.save(PurchaseEntity.from(purchase));
    }

    @Override
    public Optional<Purchase> findById(UUID id) {
        return jpa.findById(id).map(PurchaseEntity::toDomain);
    }

    @Override
    public Optional<UUID> findCustomerOf(UUID id) {
        return jpa.findCustomerIdById(id);
    }

    @Override
    public List<Purchase> findByCustomer(UUID customerId) {
        return jpa.findByCustomerIdOrderByPurchasedOnDescCreatedAtDesc(customerId).stream()
                .map(PurchaseEntity::toDomain)
                .toList();
    }

    @Override
    public List<Purchase> findRecent(int limit) {
        return jpa.findRecent(Limit.of(limit)).stream()
                .map(PurchaseEntity::toDomain)
                .toList();
    }

    @Override
    public List<Purchase> findUnchecked() {
        return toDomain(jpa.findActiveByPayment(Purchase.Payment.UNCHECKED, Limit.unlimited()));
    }

    @Override
    public List<Purchase> findRecentPaid(int limit) {
        return toDomain(jpa.findActiveByPayment(Purchase.Payment.PAID, Limit.of(limit)));
    }

    @Override
    public List<DailySales> findDailySales(LocalDate from, LocalDate to) {
        return jpa.findDailySales(from, to);
    }

    private static List<Purchase> toDomain(List<PurchaseEntity> entities) {
        return entities.stream().map(PurchaseEntity::toDomain).toList();
    }
}
