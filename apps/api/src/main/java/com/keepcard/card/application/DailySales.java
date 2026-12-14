package com.keepcard.card.application;

import java.time.LocalDate;
import java.util.UUID;

/**
 * What one product sold on one day.
 *
 * @param day the day of the purchases
 * @param productId the catalog product
 * @param quantity units sold
 * @param revenue amount paid in cents, at the prices copied into the purchases
 */
public record DailySales(LocalDate day, UUID productId, long quantity, long revenue) {}
