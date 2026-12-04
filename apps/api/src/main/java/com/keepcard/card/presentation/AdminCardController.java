package com.keepcard.card.presentation;

import com.keepcard.card.application.IssueCard;
import com.keepcard.card.application.ListCards;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Card issuing for admins; {@code /api/admin/**} is restricted to the ADMIN role. */
@RestController
@RequestMapping("/api/admin/cards")
public class AdminCardController {

    private final IssueCard issueCard;
    private final ListCards listCards;

    /**
     * Creates the controller.
     *
     * @param issueCard issue use case
     * @param listCards list use case
     */
    public AdminCardController(IssueCard issueCard, ListCards listCards) {
        this.issueCard = issueCard;
        this.listCards = listCards;
    }

    /**
     * Lists every card with its owner, newest number first.
     *
     * @return the cards
     */
    @GetMapping
    public List<CardResponse> list() {
        return listCards.handle().stream().map(CardResponse::from).toList();
    }

    /**
     * Issues a card with the next number.
     *
     * @param request an existing customer's id or a new customer's name
     * @return the new card
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CardResponse issue(@Valid @RequestBody IssueCardRequest request) {
        var customerId = request.customerId();
        var issued = customerId != null
                ? issueCard.toCustomer(customerId)
                : issueCard.toNewCustomer(
                        Objects.requireNonNull(request.customerName(), "customerName"), request.customerPhone());
        return CardResponse.from(issued);
    }
}
