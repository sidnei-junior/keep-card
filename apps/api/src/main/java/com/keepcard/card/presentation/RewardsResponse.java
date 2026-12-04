package com.keepcard.card.presentation;

import com.keepcard.card.application.ListRewards;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * The stamps an account can spend and the rewards.
 *
 * @param available stamps not spent yet, in hundredths
 * @param rewards active rewards, cheapest first
 */
public record RewardsResponse(int available, List<Reward> rewards) {

    /**
     * A reward and how far the account is from it.
     *
     * @param productId the reward product
     * @param name product name
     * @param cost stamps it costs, in hundredths
     * @param missing stamps still missing, in hundredths; zero when it can be taken now
     */
    public record Reward(UUID productId, String name, int cost, int missing) {}

    /**
     * Maps the rewards.
     *
     * @param rewards the account's stamps and rewards
     * @return the response
     */
    public static RewardsResponse from(ListRewards.Rewards rewards) {
        return new RewardsResponse(
                rewards.available(),
                rewards.rewards().stream()
                        .map(reward -> new Reward(
                                reward.product().id(),
                                reward.product().name(),
                                Objects.requireNonNull(reward.product().rewardCost(), "rewardCost"),
                                reward.missing()))
                        .toList());
    }
}
