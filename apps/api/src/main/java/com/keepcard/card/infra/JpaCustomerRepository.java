package com.keepcard.card.infra;

import com.keepcard.card.application.CustomerRepository;
import com.keepcard.card.domain.Customer;
import java.util.Optional;
import java.util.UUID;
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
}
