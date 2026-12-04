package com.keepcard.card.infra;

import com.keepcard.card.domain.Customer;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** JPA mapping of the {@code customers} table. */
@Entity
@Table(name = "customers")
public class CustomerEntity {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String name;

    @Column(name = "account_id")
    private @Nullable UUID accountId;

    @Column(name = "linked_at")
    private @Nullable Instant linkedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    private @Nullable String phone;

    /** For JPA only. */
    @SuppressWarnings("NullAway.Init")
    protected CustomerEntity() {}

    private CustomerEntity(Customer customer) {
        this.id = customer.id();
        this.name = customer.name();
        this.accountId = customer.accountId();
        this.linkedAt = customer.linkedAt();
        this.createdAt = customer.createdAt();
        this.phone = customer.phone();
    }

    /**
     * Maps a domain customer to an entity.
     *
     * @param customer the customer
     * @return the entity
     */
    public static CustomerEntity from(Customer customer) {
        return new CustomerEntity(customer);
    }

    /**
     * Maps this entity back to the domain.
     *
     * @return the customer
     */
    public Customer toDomain() {
        return new Customer(id, name, accountId, linkedAt, createdAt, phone);
    }
}
