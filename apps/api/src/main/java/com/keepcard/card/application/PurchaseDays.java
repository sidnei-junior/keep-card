package com.keepcard.card.application;

import com.keepcard.card.domain.Purchase;
import java.time.Clock;
import java.time.LocalDate;
import org.jspecify.annotations.Nullable;

/** The day a purchase is recorded on: chosen by the admin, today by default, never in the future. */
final class PurchaseDays {

    private PurchaseDays() {}

    /**
     * Resolves the day.
     *
     * @param requested the day the admin picked, or {@code null} for today
     * @param clock time source
     * @return the day
     * @throws PurchaseDateInFutureException when the day is after today in the store's time zone
     */
    static LocalDate resolve(@Nullable LocalDate requested, Clock clock) {
        var today = LocalDate.now(clock.withZone(Purchase.STORE_ZONE));
        if (requested == null) {
            return today;
        }
        if (requested.isAfter(today)) {
            throw new PurchaseDateInFutureException(requested);
        }
        return requested;
    }
}
