package com.keepcard.production.presentation;

import com.keepcard.production.application.ListProduction;
import com.keepcard.production.application.RecordProduction;
import com.keepcard.production.application.SummarizeProduction;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Production log for admins; {@code /api/admin/**} is restricted to the ADMIN role. */
@RestController
@RequestMapping("/api/admin/production")
public class AdminProductionController {

    private final RecordProduction recordProduction;
    private final ListProduction listProduction;
    private final SummarizeProduction summarizeProduction;

    /**
     * Creates the controller.
     *
     * @param recordProduction record use case
     * @param listProduction list use case
     * @param summarizeProduction insights use case
     */
    public AdminProductionController(
            RecordProduction recordProduction, ListProduction listProduction, SummarizeProduction summarizeProduction) {
        this.recordProduction = recordProduction;
        this.listProduction = listProduction;
        this.summarizeProduction = summarizeProduction;
    }

    /**
     * Lists a month of production.
     *
     * @param month the month, such as {@code 2026-12}, or none for the current one
     * @return totals and the days with production, newest first
     */
    @GetMapping
    public ProductionMonthResponse list(@RequestParam(required = false) @Nullable YearMonth month) {
        return ProductionMonthResponse.from(listProduction.handle(month));
    }

    /**
     * Compares a month of production with what was sold.
     *
     * @param month the month, such as {@code 2026-12}, or none for the current one
     * @param products ids of the products to count, comma separated; none counts every product
     * @return totals, stock and every day of the month up to today
     */
    @GetMapping("/insights")
    public ProductionInsightsResponse insights(
            @RequestParam(required = false) @Nullable YearMonth month,
            @RequestParam(defaultValue = "") Set<UUID> products) {
        return ProductionInsightsResponse.from(summarizeProduction.handle(month, products));
    }

    /**
     * Replaces what was made on a day.
     *
     * @param day the day, such as {@code 2026-12-15}
     * @param request units per product
     * @return the day as stored
     */
    @PutMapping("/{day}")
    public ProductionDayResponse record(@PathVariable LocalDate day, @Valid @RequestBody ProductionRequest request) {
        return ProductionDayResponse.from(recordProduction.handle(day, request.quantities()));
    }
}
