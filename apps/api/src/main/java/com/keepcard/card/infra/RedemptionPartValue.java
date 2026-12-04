package com.keepcard.card.infra;

import com.keepcard.card.domain.Redemption;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.util.UUID;

/** JPA mapping of a {@code redemption_parts} row; the line number is the list position. */
@Embeddable
public class RedemptionPartValue {

    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    @Column(nullable = false)
    private int amount;

    /** For JPA only. */
    @SuppressWarnings("NullAway.Init")
    protected RedemptionPartValue() {}

    private RedemptionPartValue(Redemption.Part part) {
        this.customerId = part.customerId();
        this.amount = part.amount();
    }

    /**
     * Maps a domain part.
     *
     * @param part the part
     * @return the value
     */
    public static RedemptionPartValue from(Redemption.Part part) {
        return new RedemptionPartValue(part);
    }

    /**
     * Maps this value back to the domain.
     *
     * @return the part
     */
    public Redemption.Part toDomain() {
        return new Redemption.Part(customerId, amount);
    }
}
