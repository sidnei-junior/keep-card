package com.keepcard.card.presentation;

import com.keepcard.card.application.ListMyCards;
import com.keepcard.card.domain.Card;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The logged-in customer's cards. */
@RestController
@RequestMapping("/api/cards")
public class CardController {

    private final ListMyCards listMyCards;

    /**
     * Creates the controller.
     *
     * @param listMyCards the use case
     */
    public CardController(ListMyCards listMyCards) {
        this.listMyCards = listMyCards;
    }

    /**
     * Lists the cards of the bearer token's account, including cards of customers linked to it.
     *
     * @param jwt the authenticated token
     * @return the cards, newest number first
     */
    @GetMapping("/me")
    public List<MyCardResponse> mine(@AuthenticationPrincipal Jwt jwt) {
        return listMyCards.handle(UUID.fromString(jwt.getSubject())).stream()
                .map(MyCardResponse::from)
                .toList();
    }

    /**
     * A card as its owner sees it.
     *
     * @param id card id
     * @param number sequential number; apps show it zero-padded
     * @param issuedAt issue time
     * @param stampCapacity stamps that fill the card, for drawing its slots
     */
    public record MyCardResponse(UUID id, long number, Instant issuedAt, int stampCapacity) {

        /**
         * Maps a domain card.
         *
         * @param card the card
         * @return the response
         */
        public static MyCardResponse from(Card card) {
            return new MyCardResponse(card.id(), card.number(), card.issuedAt(), Card.STAMP_CAPACITY);
        }
    }
}
