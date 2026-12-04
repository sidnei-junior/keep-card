package com.keepcard.card.infra;

import com.keepcard.card.application.StampLedger;
import com.keepcard.card.domain.StampEntry;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Repository;

/** {@link StampLedger} backed by the {@code stamp_entries} table. */
@Repository
public class JpaStampLedger implements StampLedger {

    private final StampEntryJpaRepository jpa;

    /**
     * Creates the ledger.
     *
     * @param jpa Spring Data repository
     */
    public JpaStampLedger(StampEntryJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public void append(StampEntry entry) {
        jpa.save(StampEntryEntity.from(entry));
    }

    @Override
    public Map<UUID, Integer> earnedBy(Collection<UUID> customerIds) {
        var earned = new HashMap<UUID, Integer>();
        customerIds.forEach(id -> earned.put(id, 0));
        if (!customerIds.isEmpty()) {
            jpa.sumByCustomer(customerIds)
                    .forEach(total -> earned.put(total.getCustomerId(), Math.toIntExact(total.getTotal())));
        }
        return earned;
    }
}
