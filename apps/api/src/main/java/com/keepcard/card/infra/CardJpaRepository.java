package com.keepcard.card.infra;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** Spring Data access to {@link CardEntity}. */
public interface CardJpaRepository extends JpaRepository<CardEntity, UUID> {

    /**
     * Takes the next value of {@code card_number_seq}.
     *
     * @return the next card number
     */
    @Query(value = "select nextval('card_number_seq')", nativeQuery = true)
    long nextNumber();

    /**
     * Lists every card, newest number first.
     *
     * @return the cards
     */
    List<CardEntity> findAllByOrderByNumberDesc();

    /**
     * Finds a card by its number.
     *
     * @param number the sequential number
     * @return the entity, if any
     */
    Optional<CardEntity> findByNumber(long number);

    /**
     * Lists the cards of several customers, newest number first.
     *
     * @param customerIds the owners
     * @return the entities
     */
    List<CardEntity> findAllByCustomerIdInOrderByNumberDesc(Collection<UUID> customerIds);
}
