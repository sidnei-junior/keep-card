package com.keepcard.card.presentation;

import com.keepcard.card.application.ListRewards;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The rewards as the logged-in customer sees them. */
@RestController
@RequestMapping("/api/rewards")
public class RewardController {

    private final ListRewards listRewards;

    /**
     * Creates the controller.
     *
     * @param listRewards the use case
     */
    public RewardController(ListRewards listRewards) {
        this.listRewards = listRewards;
    }

    /**
     * Lists the rewards with the stamps the bearer token's account can spend.
     *
     * @param jwt the authenticated token
     * @return the stamps available and the rewards, cheapest first
     */
    @GetMapping("/me")
    public RewardsResponse mine(@AuthenticationPrincipal Jwt jwt) {
        return RewardsResponse.from(listRewards.forAccount(UUID.fromString(jwt.getSubject())));
    }
}
