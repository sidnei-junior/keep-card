package com.keepcard.card.infra;

import com.keepcard.card.application.RedeemedProduct;
import com.keepcard.card.application.RedemptionRepository;
import com.keepcard.card.domain.Redemption;
import java.time.Instant;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Repository;

/** {@link RedemptionRepository} backed by PostgreSQL through JPA. */
@Repository
public class JpaRedemptionRepository implements RedemptionRepository {

    private final RedemptionJpaRepository jpa;

    /**
     * Creates the repository.
     *
     * @param jpa Spring Data repository
     */
    public JpaRedemptionRepository(RedemptionJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public void save(Redemption redemption) {
        jpa.save(RedemptionEntity.from(redemption));
    }

    @Override
    public Optional<Redemption> findById(UUID id) {
        return jpa.findById(id).map(RedemptionEntity::toDomain);
    }

    @Override
    public Optional<UUID> findCustomerOf(UUID id) {
        return jpa.findCustomerIdById(id);
    }

    @Override
    public Map<UUID, Integer> redeemedBy(Collection<UUID> customerIds) {
        var redeemed = new HashMap<UUID, Integer>();
        customerIds.forEach(id -> redeemed.put(id, 0));
        if (!customerIds.isEmpty()) {
            jpa.sumActiveByCustomer(customerIds)
                    .forEach(total -> redeemed.put(total.getCustomerId(), Math.toIntExact(total.getTotal())));
        }
        return redeemed;
    }

    @Override
    public List<Redemption> findByCustomers(Collection<UUID> customerIds) {
        if (customerIds.isEmpty()) {
            return List.of();
        }
        return jpa.findByCustomerIdInOrderByCreatedAtDesc(customerIds).stream()
                .map(RedemptionEntity::toDomain)
                .toList();
    }

    @Override
    public List<Redemption> findRecent(int limit) {
        return jpa.findRecent(Limit.of(limit)).stream()
                .map(RedemptionEntity::toDomain)
                .toList();
    }

    @Override
    public List<RedeemedProduct> findActiveBetween(Instant from, Instant to) {
        return jpa.findActiveBetween(from, to);
    }
}
