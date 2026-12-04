package com.keepcard.card.infra;

import com.keepcard.card.application.CardRepository;
import com.keepcard.card.domain.Card;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

/** {@link CardRepository} backed by PostgreSQL through JPA, with numbers from {@code card_number_seq}. */
@Repository
public class JpaCardRepository implements CardRepository {

    private final CardJpaRepository jpa;

    /**
     * Creates the repository.
     *
     * @param jpa Spring Data repository
     */
    public JpaCardRepository(CardJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public long nextNumber() {
        return jpa.nextNumber();
    }

    @Override
    public void save(Card card) {
        jpa.save(CardEntity.from(card));
    }

    @Override
    public List<Card> findAll() {
        return jpa.findAllByOrderByNumberDesc().stream()
                .map(CardEntity::toDomain)
                .toList();
    }

    @Override
    public Optional<Card> findByNumber(long number) {
        return jpa.findByNumber(number).map(CardEntity::toDomain);
    }

    @Override
    public List<Card> findAllByCustomerIds(Collection<UUID> customerIds) {
        if (customerIds.isEmpty()) {
            return List.of();
        }
        return jpa.findAllByCustomerIdInOrderByNumberDesc(customerIds).stream()
                .map(CardEntity::toDomain)
                .toList();
    }
}
