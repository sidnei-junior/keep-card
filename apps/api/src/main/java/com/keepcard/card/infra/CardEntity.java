package com.keepcard.card.infra;

import com.keepcard.card.domain.Card;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** JPA mapping of the {@code cards} table. */
@Entity
@Table(name = "cards")
public class CardEntity {

    @Id
    private UUID id;

    @Column(nullable = false, unique = true)
    private long number;

    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    @Column(name = "issued_at", nullable = false)
    private Instant issuedAt;

    /** For JPA only. */
    @SuppressWarnings("NullAway.Init")
    protected CardEntity() {}

    private CardEntity(Card card) {
        this.id = card.id();
        this.number = card.number();
        this.customerId = card.customerId();
        this.issuedAt = card.issuedAt();
    }

    /**
     * Maps a domain card to an entity.
     *
     * @param card the card
     * @return the entity
     */
    public static CardEntity from(Card card) {
        return new CardEntity(card);
    }

    /**
     * Maps this entity back to the domain.
     *
     * @return the card
     */
    public Card toDomain() {
        return new Card(id, number, customerId, issuedAt);
    }
}
