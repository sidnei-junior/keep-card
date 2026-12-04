package com.keepcard.card.application;

import com.keepcard.card.domain.Redemption;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Stores redemptions with the stamps each customer paid. */
public interface RedemptionRepository {

    /**
     * Saves a new or changed redemption.
     *
     * @param redemption the redemption
     */
    void save(Redemption redemption);

    /**
     * Finds a redemption by id.
     *
     * @param id redemption id
     * @return the redemption, if any
     */
    Optional<Redemption> findById(UUID id);

    /**
     * Finds who a redemption was made for without loading it.
     *
     * @param id redemption id
     * @return the chosen customer's id, if the redemption exists
     */
    Optional<UUID> findCustomerOf(UUID id);

    /**
     * Sums the stamps each customer spent on rewards that were not cancelled.
     *
     * @param customerIds the customers
     * @return stamps in hundredths per customer; customers without redemptions map to zero
     */
    Map<UUID, Integer> redeemedBy(Collection<UUID> customerIds);

    /**
     * Lists the redemptions made for any of the customers, newest first.
     *
     * @param customerIds the chosen customers
     * @return the redemptions, cancelled ones included
     */
    List<Redemption> findByCustomers(Collection<UUID> customerIds);

    /**
     * Lists the latest redemptions of the store, newest first.
     *
     * @param limit most results
     * @return the redemptions, cancelled ones included
     */
    List<Redemption> findRecent(int limit);
}
