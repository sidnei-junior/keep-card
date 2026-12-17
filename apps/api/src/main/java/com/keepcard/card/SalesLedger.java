package com.keepcard.card;

import java.time.LocalDate;
import java.util.List;

/** Read-only view of what the store sold, for other modules, which must not read the card module's tables. */
public interface SalesLedger {

    /**
     * Sums the units of each product sold on each day of a period, ignoring cancelled purchases.
     *
     * @param from first day
     * @param to last day, included
     * @return one entry per day and product with sales, oldest day first
     */
    List<SoldUnits> soldBetween(LocalDate from, LocalDate to);
}
