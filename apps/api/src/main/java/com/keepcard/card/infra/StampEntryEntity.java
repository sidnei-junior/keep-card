package com.keepcard.card.infra;

import com.keepcard.card.domain.StampEntry;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** JPA mapping of the {@code stamp_entries} table; rows are only inserted. */
@Entity
@Table(name = "stamp_entries")
public class StampEntryEntity {

    @Id
    private UUID id;

    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    @Column(name = "purchase_id", nullable = false)
    private UUID purchaseId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StampEntry.Kind kind;

    @Column(nullable = false)
    private int amount;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    /** For JPA only. */
    @SuppressWarnings("NullAway.Init")
    protected StampEntryEntity() {}

    private StampEntryEntity(StampEntry entry) {
        this.id = entry.id();
        this.customerId = entry.customerId();
        this.purchaseId = entry.purchaseId();
        this.kind = entry.kind();
        this.amount = entry.amount();
        this.createdAt = entry.createdAt();
    }

    /**
     * Maps a domain entry.
     *
     * @param entry the entry
     * @return the entity
     */
    public static StampEntryEntity from(StampEntry entry) {
        return new StampEntryEntity(entry);
    }
}
