package com.keepcard.card.presentation;

import com.keepcard.card.application.CancelRedemption;
import com.keepcard.card.application.ListRedemptions;
import com.keepcard.card.application.ListRewards;
import com.keepcard.card.application.RedeemReward;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Reward redemptions for admins; {@code /api/admin/**} is restricted to the ADMIN role. */
@RestController
@RequestMapping("/api/admin/redemptions")
public class AdminRedemptionController {

    private final RedeemReward redeemReward;
    private final CancelRedemption cancelRedemption;
    private final ListRedemptions listRedemptions;
    private final ListRewards listRewards;

    /**
     * Creates the controller.
     *
     * @param redeemReward redeem use case
     * @param cancelRedemption cancel use case
     * @param listRedemptions list use case
     * @param listRewards rewards with the customer's stamps
     */
    public AdminRedemptionController(
            RedeemReward redeemReward,
            CancelRedemption cancelRedemption,
            ListRedemptions listRedemptions,
            ListRewards listRewards) {
        this.redeemReward = redeemReward;
        this.cancelRedemption = cancelRedemption;
        this.listRedemptions = listRedemptions;
        this.listRewards = listRewards;
    }

    /**
     * Lists redemptions, newest first.
     *
     * @param customerId one customer's redemptions, or none for the latest 50 of the store
     * @return the redemptions, cancelled ones included
     */
    @GetMapping
    public List<RedemptionResponse> list(@RequestParam(required = false) @Nullable UUID customerId) {
        return listRedemptions.handle(customerId).stream()
                .map(RedemptionResponse::from)
                .toList();
    }

    /**
     * Lists the rewards with what the customer's account can spend.
     *
     * @param customerId a customer linked to an account
     * @return the stamps available and the rewards
     */
    @GetMapping("/rewards")
    public RewardsResponse rewards(@RequestParam UUID customerId) {
        return RewardsResponse.from(listRewards.forCustomer(customerId));
    }

    /**
     * Redeems a reward, paying with the account's stamps, oldest card first.
     *
     * @param request the customer and the reward
     * @return the redemption and the account's cards
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RedemptionResponse.Outcome redeem(@Valid @RequestBody RedemptionRequest request) {
        return RedemptionResponse.from(redeemReward.handle(request.customerId(), request.productId()));
    }

    /**
     * Cancels a redemption, keeping it in the history and giving the stamps back.
     *
     * @param id redemption id
     * @return the redemption and the account's cards
     */
    @PostMapping("/{id}/cancel")
    public RedemptionResponse.Outcome cancel(@PathVariable UUID id) {
        return RedemptionResponse.from(cancelRedemption.handle(id));
    }
}
