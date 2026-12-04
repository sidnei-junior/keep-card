package com.keepcard.card.infra;

import com.keepcard.card.domain.PurchaseItem;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.util.UUID;

/** JPA mapping of a {@code purchase_items} row; the line number is the list position. */
@Embeddable
public class PurchaseItemValue {

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    @Column(name = "product_name", nullable = false)
    private String productName;

    @Column(name = "unit_price", nullable = false)
    private int unitPrice;

    @Column(name = "stamp_value", nullable = false)
    private int stampValue;

    @Column(nullable = false)
    private int quantity;

    /** For JPA only. */
    @SuppressWarnings("NullAway.Init")
    protected PurchaseItemValue() {}

    private PurchaseItemValue(PurchaseItem item) {
        this.productId = item.productId();
        this.productName = item.productName();
        this.unitPrice = item.unitPrice();
        this.stampValue = item.stampValue();
        this.quantity = item.quantity();
    }

    /**
     * Maps a domain item.
     *
     * @param item the item
     * @return the value
     */
    public static PurchaseItemValue from(PurchaseItem item) {
        return new PurchaseItemValue(item);
    }

    /**
     * Maps this value back to the domain.
     *
     * @return the item
     */
    public PurchaseItem toDomain() {
        return new PurchaseItem(productId, productName, unitPrice, stampValue, quantity);
    }
}
