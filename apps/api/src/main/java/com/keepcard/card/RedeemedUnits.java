package com.keepcard.card;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Units of one product handed out as rewards on a day.
 *
 * @param day the redemption day, in the store's time zone
 * @param productId the catalog product
 * @param quantity units redeemed, cancelled redemptions left out
 * @param cost what they cost the store to make, in cents, at the production costs copied when redeemed
 */
public record RedeemedUnits(LocalDate day, UUID productId, long quantity, long cost) {}
