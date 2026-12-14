package com.keepcard.card.presentation;

import com.keepcard.card.application.SummarizeSales;
import java.time.YearMonth;
import org.jspecify.annotations.Nullable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Reports for the admin panel; {@code /api/admin/**} is restricted to the ADMIN role. */
@RestController
@RequestMapping("/api/admin/insights")
public class AdminInsightsController {

    private final SummarizeSales summarizeSales;

    /**
     * Creates the controller.
     *
     * @param summarizeSales monthly sales use case
     */
    public AdminInsightsController(SummarizeSales summarizeSales) {
        this.summarizeSales = summarizeSales;
    }

    /**
     * Summarizes a month of sales.
     *
     * @param month the month, such as {@code 2026-12}, or none for the current one
     * @return totals, sales per product and per day, and the previous period
     */
    @GetMapping("/sales")
    public SalesSummaryResponse sales(@RequestParam(required = false) @Nullable YearMonth month) {
        return SalesSummaryResponse.from(summarizeSales.handle(month));
    }
}
