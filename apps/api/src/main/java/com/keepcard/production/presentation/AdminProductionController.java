package com.keepcard.production.presentation;

import com.keepcard.production.application.ListProduction;
import com.keepcard.production.application.RecordProduction;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.time.YearMonth;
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

    /**
     * Creates the controller.
     *
     * @param recordProduction record use case
     * @param listProduction list use case
     */
    public AdminProductionController(RecordProduction recordProduction, ListProduction listProduction) {
        this.recordProduction = recordProduction;
        this.listProduction = listProduction;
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
