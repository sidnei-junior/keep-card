package com.keepcard.card.infra;

import com.keepcard.card.application.CustomerRepository;
import com.keepcard.card.domain.Customer;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Repository;

/** {@link CustomerRepository} backed by PostgreSQL through JPA. */
@Repository
public class JpaCustomerRepository implements CustomerRepository {

    private final CustomerJpaRepository jpa;

    /**
     * Creates the repository.
     *
     * @param jpa Spring Data repository
     */
    public JpaCustomerRepository(CustomerJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public void save(Customer customer) {
        jpa.save(CustomerEntity.from(customer));
    }

    @Override
    public Optional<Customer> findById(UUID id) {
        return jpa.findById(id).map(CustomerEntity::toDomain);
    }

    @Override
    public Optional<Customer> lockById(UUID id) {
        return jpa.lockById(id).map(CustomerEntity::toDomain);
    }

    @Override
    public List<Customer> findAllById(Collection<UUID> ids) {
        return jpa.findAllById(ids).stream().map(CustomerEntity::toDomain).toList();
    }

    @Override
    public List<Customer> searchByName(String query, int limit) {
        var escaped = query.strip()
                .toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return jpa.searchByName("%" + escaped + "%", Limit.of(limit)).stream()
                .map(CustomerEntity::toDomain)
                .toList();
    }

    @Override
    public List<Customer> searchByPhone(String digits, int limit) {
        if (!digits.chars().allMatch(Character::isDigit)) {
            throw new IllegalArgumentException("Phone search takes digits only");
        }
        return jpa.searchByPhone("%" + digits + "%", Limit.of(limit)).stream()
                .map(CustomerEntity::toDomain)
                .toList();
    }

    @Override
    public List<Customer> findAllByAccountIds(Collection<UUID> accountIds) {
        if (accountIds.isEmpty()) {
            return List.of();
        }
        return jpa.findAllByAccountIdIn(accountIds).stream()
                .map(CustomerEntity::toDomain)
                .toList();
    }
}
