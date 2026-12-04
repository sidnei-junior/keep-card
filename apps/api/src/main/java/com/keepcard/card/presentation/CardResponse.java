package com.keepcard.card.presentation;

import com.keepcard.card.application.CardWithOwner;
import com.keepcard.card.application.CustomerView;
import com.keepcard.card.domain.Card;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Admin view of a card.
 *
 * @param id card id
 * @param number sequential number; apps show it zero-padded
 * @param issuedAt issue time
 * @param stamps stamps on the card, in hundredths
 * @param redeemed stamps of the card spent on rewards, in hundredths
 * @param stampCapacity stamps that fill the card
 * @param customer the owner
 */
public record CardResponse(
        UUID id, long number, Instant issuedAt, int stamps, int redeemed, int stampCapacity, Owner customer) {

    /**
     * Maps a card with its owner.
     *
     * @param card the card
     * @return the response
     */
    public static CardResponse from(CardWithOwner card) {
        return new CardResponse(
                card.card().id(),
                card.card().number(),
                card.card().issuedAt(),
                card.stamps(),
                card.redeemed(),
                Card.STAMP_CAPACITY,
                Owner.from(card.owner()));
    }

    /**
     * The card's owner.
     *
     * @param id customer id
     * @param name customer name
     * @param accountId linked account, or {@code null} while anonymous; the target when linking another customer
     * @param email linked account's email, or {@code null} while anonymous
     * @param phone phone digits, or {@code null} when not given
     * @param anonymous whether the customer has no account
     */
    public record Owner(
            UUID id,
            String name,
            @Nullable UUID accountId,
            @Nullable String email,
            @Nullable String phone,
            boolean anonymous) {

        /**
         * Maps a customer view.
         *
         * @param view the customer and email
         * @return the owner
         */
        public static Owner from(CustomerView view) {
            var customer = view.customer();
            return new Owner(
                    customer.id(),
                    customer.name(),
                    customer.accountId(),
                    view.email(),
                    customer.phone(),
                    customer.isAnonymous());
        }
    }
}
