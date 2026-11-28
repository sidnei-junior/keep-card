package com.keepcard.card.infra;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data access to {@link CustomerEntity}. */
public interface CustomerJpaRepository extends JpaRepository<CustomerEntity, UUID> {}
