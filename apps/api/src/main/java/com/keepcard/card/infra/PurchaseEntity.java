package com.keepcard.card.infra;

import com.keepcard.card.domain.Purchase;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** JPA mapping of the {@code purchases} table and its {@code purchase_items}. */
@Entity
@Table(name = "purchases")
public class PurchaseEntity {

    @Id
    private UUID id;

    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    @Column(name = "purchased_on", nullable = false)
    private LocalDate purchasedOn;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "purchase_items", joinColumns = @JoinColumn(name = "purchase_id"))
    @OrderColumn(name = "line")
    private List<PurchaseItemValue> items = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Purchase.Status status;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", nullable = false)
    private Purchase.Payment payment;

    @Column(name = "paid_at")
    private @Nullable Instant paidAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    /** For JPA only. */
    @SuppressWarnings("NullAway.Init")
    protected PurchaseEntity() {}

    private PurchaseEntity(Purchase purchase) {
        this.id = purchase.id();
        this.customerId = purchase.customerId();
        this.purchasedOn = purchase.purchasedOn();
        this.items = new ArrayList<>(
                purchase.items().stream().map(PurchaseItemValue::from).toList());
        this.status = purchase.status();
        this.payment = purchase.payment();
        this.paidAt = purchase.paidAt();
        this.createdAt = purchase.createdAt();
        this.updatedAt = purchase.updatedAt();
    }

    /**
     * Maps a domain purchase.
     *
     * @param purchase the purchase
     * @return the entity
     */
    public static PurchaseEntity from(Purchase purchase) {
        return new PurchaseEntity(purchase);
    }

    /**
     * Maps this entity back to the domain.
     *
     * @return the purchase
     */
    public Purchase toDomain() {
        return new Purchase(
                id,
                customerId,
                purchasedOn,
                items.stream().map(PurchaseItemValue::toDomain).toList(),
                status,
                payment,
                paidAt,
                createdAt,
                updatedAt);
    }
}
