package com.keepcard.production.application;

import com.keepcard.production.domain.ProductionEntry;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** Stores production entries. */
public interface ProductionRepository {

    /**
     * Lists the entries of a period.
     *
     * @param from first day, included
     * @param to last day, included
     * @return the entries, in no particular order
     */
    List<ProductionEntry> findBetween(LocalDate from, LocalDate to);

    /**
     * Replaces every entry of a day.
     *
     * @param day the day
     * @param entries the day's new entries, possibly none
     * @param recordedAt when the admin saved them
     */
    void replaceDay(LocalDate day, List<ProductionEntry> entries, Instant recordedAt);
}
