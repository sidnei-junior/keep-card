package com.keepcard.card.application;

import com.keepcard.card.domain.StampEntry;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;

/** Append-only record of stamp changes; balances are sums of entries. */
public interface StampLedger {

    /**
     * Records an entry.
     *
     * @param entry the change
     */
    void append(StampEntry entry);

    /**
     * Sums the stamps each customer earned, credits minus reversals.
     *
     * @param customerIds the customers
     * @return stamps in hundredths per customer; customers without entries map to zero
     */
    Map<UUID, Integer> earnedBy(Collection<UUID> customerIds);
}
