package com.keepcard.card.infra;

import com.keepcard.card.application.DailySales;
import com.keepcard.card.application.Paged;
import com.keepcard.card.application.PurchaseFilter;
import com.keepcard.card.application.PurchaseRepository;
import com.keepcard.card.domain.Purchase;
import jakarta.persistence.criteria.Predicate;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

/** {@link PurchaseRepository} backed by PostgreSQL through JPA. */
@Repository
public class JpaPurchaseRepository implements PurchaseRepository {

    private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "purchasedOn", "createdAt", "id");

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
    public Paged<Purchase> findPage(PurchaseFilter filter, int page, int size) {
        var found = jpa.findAll(matching(filter), PageRequest.of(page - 1, size, NEWEST_FIRST));
        return new Paged<>(toDomain(found.getContent()), found.getTotalElements());
    }

    @Override
    public List<DailySales> findDailySales(LocalDate from, LocalDate to) {
        return jpa.findDailySales(from, to);
    }

    private static Specification<PurchaseEntity> matching(PurchaseFilter filter) {
        return (purchase, query, criteria) -> {
            var conditions = new ArrayList<Predicate>();
            if (filter.customerId() != null) {
                conditions.add(criteria.equal(purchase.get("customerId"), filter.customerId()));
            }
            if (filter.payment() != null) {
                conditions.add(criteria.equal(purchase.get("status"), Purchase.Status.ACTIVE));
                conditions.add(criteria.equal(purchase.get("payment"), filter.payment()));
            }
            if (filter.day() != null) {
                conditions.add(criteria.equal(purchase.get("purchasedOn"), filter.day()));
            }
            return criteria.and(conditions.toArray(Predicate[]::new));
        };
    }

    private static List<Purchase> toDomain(List<PurchaseEntity> entities) {
        return entities.stream().map(PurchaseEntity::toDomain).toList();
    }
}
