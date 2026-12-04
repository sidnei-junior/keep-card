package com.keepcard.card.infra;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** Spring Data access to {@link StampEntryEntity}. */
public interface StampEntryJpaRepository extends JpaRepository<StampEntryEntity, UUID> {

    /** Sum of one customer's entries. */
    interface CustomerTotal {

        /**
         * The customer.
         *
         * @return customer id
         */
        UUID getCustomerId();

        /**
         * The sum of the customer's entries.
         *
         * @return stamps in hundredths
         */
        long getTotal();
    }

    /**
     * Sums the entries of several customers.
     *
     * @param customerIds the customers
     * @return one total per customer that has entries
     */
    @Query("select e.customerId as customerId, sum(e.amount) as total from StampEntryEntity e"
            + " where e.customerId in :customerIds group by e.customerId")
    List<CustomerTotal> sumByCustomer(Collection<UUID> customerIds);
}
