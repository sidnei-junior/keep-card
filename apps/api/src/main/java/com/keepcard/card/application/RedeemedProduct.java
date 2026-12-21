package com.keepcard.card.application;

import java.time.Instant;
import java.util.UUID;

/**
 * One unit handed out by an active redemption.
 *
 * @param redeemedAt when it was redeemed
 * @param productId the reward product
 */
public record RedeemedProduct(Instant redeemedAt, UUID productId) {}
