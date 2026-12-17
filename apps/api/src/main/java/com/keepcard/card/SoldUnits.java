package com.keepcard.card;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Units of one product sold on a day.
 *
 * @param day the purchase day, in the store's time zone
 * @param productId the catalog product
 * @param quantity units sold, cancelled purchases left out
 */
public record SoldUnits(LocalDate day, UUID productId, long quantity) {}
