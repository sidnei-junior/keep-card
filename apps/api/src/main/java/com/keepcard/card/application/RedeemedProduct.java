package com.keepcard.card.application;

import java.time.Instant;
import java.util.UUID;

/**
 * One unit handed out by an active redemption.
 *
 * @param redeemedAt when it was redeemed
 * @param productId the reward product
 * @param productionCost what it cost to make, in cents, copied when redeemed
 */
public record RedeemedProduct(Instant redeemedAt, UUID productId, int productionCost) {}
