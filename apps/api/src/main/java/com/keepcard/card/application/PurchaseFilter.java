package com.keepcard.card.application;

import com.keepcard.card.domain.Purchase.Payment;
import java.time.LocalDate;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Which purchases the admin wants to see; every condition given must match.
 *
 * @param customerId one customer, or {@code null} for the store
 * @param payment a payment status, which leaves cancelled purchases out, or {@code null} for every purchase
 * @param day the day of the purchase, or {@code null} for any day
 */
public record PurchaseFilter(
        @Nullable UUID customerId,
        @Nullable Payment payment,
        @Nullable LocalDate day) {}
