package com.keepcard.card.infra;

import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

/** Spring Data access to {@link CustomerEntity}. */
public interface CustomerJpaRepository extends JpaRepository<CustomerEntity, UUID> {

    /**
     * Finds a customer with a row lock held until the transaction ends.
     *
     * @param id customer id
     * @return the entity, if any
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from CustomerEntity c where c.id = :id")
    Optional<CustomerEntity> lockById(UUID id);

    /**
     * Finds customers whose name contains a LIKE pattern, ignoring case, in alphabetical order.
     *
     * @param pattern lower-cased pattern with {@code %} and {@code _} escaped by a backslash
     * @param limit most results
     * @return the customers
     */
    @Query("select c from CustomerEntity c where lower(c.name) like :pattern escape '\\' order by lower(c.name)")
    List<CustomerEntity> searchByName(String pattern, Limit limit);

    /**
     * Finds customers whose phone matches a LIKE pattern, in alphabetical order.
     *
     * @param pattern pattern made of digits and {@code %}
     * @param limit most results
     * @return the customers
     */
    @Query("select c from CustomerEntity c where c.phone like :pattern order by lower(c.name)")
    List<CustomerEntity> searchByPhone(String pattern, Limit limit);

    /**
     * Finds the customers linked to any of the accounts.
     *
     * @param accountIds account ids
     * @return the customers
     */
    List<CustomerEntity> findAllByAccountIdIn(Collection<UUID> accountIds);
}
