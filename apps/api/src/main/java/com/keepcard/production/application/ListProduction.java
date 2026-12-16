package com.keepcard.production.application;

import com.keepcard.catalog.ProductCatalog;
import com.keepcard.production.domain.ProductionEntry;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import org.jspecify.annotations.Nullable;
import org.springframework.transaction.annotation.Transactional;

/** Lists a month of production for the admin. */
public class ListProduction {

    private final ProductionRepository production;
    private final ProductCatalog catalog;
    private final Clock clock;

    /**
     * Creates the use case.
     *
     * @param production production storage
     * @param catalog the products' current names
     * @param clock time source
     */
    public ListProduction(ProductionRepository production, ProductCatalog catalog, Clock clock) {
        this.production = production;
        this.catalog = catalog;
        this.clock = clock;
    }

    /**
     * Lists one month.
     *
     * @param requested the month, or {@code null} for the current one in the store's time zone
     * @return the days with production, newest first
     */
    @Transactional(readOnly = true)
    public ProductionMonth handle(@Nullable YearMonth requested) {
        var month = requested == null
                ? YearMonth.from(LocalDate.now(clock.withZone(ProductionEntry.STORE_ZONE)))
                : requested;
        var entries = production.findBetween(month.atDay(1), month.atEndOfMonth());
        return new ProductionMonth(month, ProductionDays.of(entries, catalog));
    }
}
