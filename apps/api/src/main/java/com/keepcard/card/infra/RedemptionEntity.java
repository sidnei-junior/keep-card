package com.keepcard.card.infra;

import com.keepcard.card.domain.Redemption;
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
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** JPA mapping of the {@code redemptions} table and its {@code redemption_parts}. */
@Entity
@Table(name = "redemptions")
public class RedemptionEntity {

    @Id
    private UUID id;

    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    @Column(name = "product_name", nullable = false)
    private String productName;

    @Column(nullable = false)
    private int cost;

    @Column(name = "production_cost", nullable = false)
    private int productionCost;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "redemption_parts", joinColumns = @JoinColumn(name = "redemption_id"))
    @OrderColumn(name = "line")
    private List<RedemptionPartValue> parts = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Redemption.Status status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    /** For JPA only. */
    @SuppressWarnings("NullAway.Init")
    protected RedemptionEntity() {}

    private RedemptionEntity(Redemption redemption) {
        this.id = redemption.id();
        this.customerId = redemption.customerId();
        this.productId = redemption.productId();
        this.productName = redemption.productName();
        this.cost = redemption.cost();
        this.productionCost = redemption.productionCost();
        this.parts = new ArrayList<>(
                redemption.parts().stream().map(RedemptionPartValue::from).toList());
        this.status = redemption.status();
        this.createdAt = redemption.createdAt();
        this.updatedAt = redemption.updatedAt();
    }

    /**
     * Maps a domain redemption.
     *
     * @param redemption the redemption
     * @return the entity
     */
    public static RedemptionEntity from(Redemption redemption) {
        return new RedemptionEntity(redemption);
    }

    /**
     * Maps this entity back to the domain.
     *
     * @return the redemption
     */
    public Redemption toDomain() {
        return new Redemption(
                id,
                customerId,
                productId,
                productName,
                cost,
                productionCost,
                parts.stream().map(RedemptionPartValue::toDomain).toList(),
                status,
                createdAt,
                updatedAt);
    }
}
