package com.keepcard.catalog.infra;

import com.keepcard.catalog.ProductColor;
import com.keepcard.catalog.domain.Product;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** JPA mapping of the {@code products} table. */
@Entity
@Table(name = "products")
public class ProductEntity {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private int price;

    @Column(name = "stamp_value", nullable = false)
    private int stampValue;

    @Column(name = "reward_cost")
    private @Nullable Integer rewardCost;

    @Column(nullable = false)
    private boolean active;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ProductColor color;

    @Column(name = "production_cost", nullable = false)
    private int productionCost;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    /** For JPA only. */
    @SuppressWarnings("NullAway.Init")
    protected ProductEntity() {}

    private ProductEntity(Product product) {
        var details = product.details();
        this.id = product.id();
        this.name = details.name();
        this.price = details.price();
        this.stampValue = details.stampValue();
        this.rewardCost = details.rewardCost();
        this.active = details.active();
        this.color = details.color();
        this.productionCost = details.productionCost();
        this.createdAt = product.createdAt();
        this.updatedAt = product.updatedAt();
    }

    /**
     * Maps a domain product to an entity.
     *
     * @param product the product
     * @return the entity
     */
    public static ProductEntity from(Product product) {
        return new ProductEntity(product);
    }

    /**
     * Maps this entity back to the domain.
     *
     * @return the product
     */
    public Product toDomain() {
        return new Product(
                id,
                new Product.Details(name, price, stampValue, rewardCost, active, color, productionCost),
                createdAt,
                updatedAt);
    }
}
