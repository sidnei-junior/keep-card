package com.keepcard.production.presentation;

import com.keepcard.production.application.ProductionMonth;
import java.time.YearMonth;
import java.util.List;

/**
 * A month of production. Money is in cents.
 *
 * @param month the month, such as {@code 2026-12}
 * @param quantity units made
 * @param cost what they cost to make
 * @param days days with production, newest first
 */
public record ProductionMonthResponse(YearMonth month, long quantity, long cost, List<ProductionDayResponse> days) {

    /**
     * Maps a month.
     *
     * @param month the month
     * @return the response
     */
    public static ProductionMonthResponse from(ProductionMonth month) {
        return new ProductionMonthResponse(
                month.month(),
                month.quantity(),
                month.cost(),
                month.days().stream().map(ProductionDayResponse::from).toList());
    }
}
