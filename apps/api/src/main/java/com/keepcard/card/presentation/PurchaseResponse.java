package com.keepcard.card.presentation;

import com.keepcard.card.application.CardStamps;
import com.keepcard.card.application.PurchaseOutcome;
import com.keepcard.card.application.PurchaseWithCustomer;
import com.keepcard.card.domain.Card;
import com.keepcard.card.domain.Purchase;
import com.keepcard.card.domain.PurchaseItem;
import com.keepcard.card.presentation.CardResponse.Owner;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Admin view of a purchase. Money is in cents and stamps in hundredths, like the catalog.
 *
 * @param id purchase id
 * @param customer the buyer
 * @param purchasedOn the day of the purchase
 * @param status {@code ACTIVE} or {@code CANCELLED}
 * @param paymentStatus {@code UNCHECKED} until an admin checks it, then {@code PAID}
 * @param paidAt when it was checked as paid, or {@code null}
 * @param items the lines with the copied product data
 * @param total amount paid
 * @param stamps stamps earned
 * @param createdAt registration time
 * @param updatedAt last change
 */
public record PurchaseResponse(
        UUID id,
        Owner customer,
        LocalDate purchasedOn,
        Purchase.Status status,
        Purchase.Payment paymentStatus,
        @Nullable Instant paidAt,
        List<Item> items,
        int total,
        int stamps,
        Instant createdAt,
        Instant updatedAt) {

    /**
     * One line of the purchase.
     *
     * @param productId the catalog product
     * @param productName name at purchase time
     * @param unitPrice price of one unit at purchase time
     * @param stampValue stamps per unit at purchase time
     * @param quantity units bought
     */
    public record Item(UUID productId, String productName, int unitPrice, int stampValue, int quantity) {

        static Item from(PurchaseItem item) {
            return new Item(item.productId(), item.productName(), item.unitPrice(), item.stampValue(), item.quantity());
        }
    }

    /**
     * A card of the buyer with its stamps, returned after registering so the admin sees where the stamps landed.
     *
     * @param id card id
     * @param number sequential number
     * @param stamps stamps on the card, in hundredths
     * @param redeemed stamps of the card spent on rewards, in hundredths
     * @param stampCapacity stamps that fill the card
     */
    public record CardState(UUID id, long number, int stamps, int redeemed, int stampCapacity) {

        static CardState from(CardStamps card) {
            return new CardState(
                    card.card().id(), card.card().number(), card.stamps(), card.redeemed(), Card.STAMP_CAPACITY);
        }
    }

    /**
     * Body returned when a purchase is registered, edited or cancelled.
     *
     * @param purchase the purchase
     * @param cards the buyer's cards, oldest first
     */
    public record Outcome(PurchaseResponse purchase, List<CardState> cards) {}

    /**
     * Maps a purchase with its buyer.
     *
     * @param found the purchase
     * @return the response
     */
    public static PurchaseResponse from(PurchaseWithCustomer found) {
        var purchase = found.purchase();
        return new PurchaseResponse(
                purchase.id(),
                Owner.from(found.customer()),
                purchase.purchasedOn(),
                purchase.status(),
                purchase.payment(),
                purchase.paidAt(),
                purchase.items().stream().map(Item::from).toList(),
                purchase.total(),
                purchase.stamps(),
                purchase.createdAt(),
                purchase.updatedAt());
    }

    /**
     * Maps a registration, edit or cancellation.
     *
     * @param outcome the purchase and the buyer's cards
     * @return the body
     */
    public static Outcome from(PurchaseOutcome outcome) {
        return new Outcome(
                from(outcome.purchase()),
                outcome.cards().stream().map(CardState::from).toList());
    }
}
