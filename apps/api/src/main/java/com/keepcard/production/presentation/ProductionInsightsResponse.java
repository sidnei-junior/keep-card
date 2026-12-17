package com.keepcard.production.presentation;

import com.keepcard.production.application.ProductionInsights;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

/**
 * Production, stock and the cost of what was sold in a month. Money is in cents.
 *
 * @param month the month, such as {@code 2026-12}
 * @param quantity units made
 * @param cost what they cost to make
 * @param batches days with production
 * @param stock stock at the end of the last day listed, possibly negative
 * @param soldCost units sold in the month times each product's current production cost
 * @param days every day of the month up to today, oldest first
 */
public record ProductionInsightsResponse(
        YearMonth month, long quantity, long cost, int batches, Stock stock, long soldCost, List<Day> days) {

    /**
     * Maps the insights.
     *
     * @param insights the insights
     * @return the response
     */
    public static ProductionInsightsResponse from(ProductionInsights insights) {
        return new ProductionInsightsResponse(
                insights.month(),
                insights.quantity(),
                insights.cost(),
                insights.batches(),
                Stock.from(insights.stock()),
                insights.soldCost(),
                insights.days().stream().map(Day::from).toList());
    }

    /**
     * Units in the freezer and what they cost to make.
     *
     * @param quantity units, negative when some production was not recorded
     * @param value units times each product's current production cost
     */
    public record Stock(long quantity, long value) {

        static Stock from(ProductionInsights.Stock stock) {
            return new Stock(stock.quantity(), stock.value());
        }
    }

    /**
     * One day of the month.
     *
     * @param day the day
     * @param made what was made, one entry per product
     * @param stock stock at the end of the day
     */
    public record Day(LocalDate day, List<Made> made, Stock stock) {

        static Day from(ProductionInsights.Day day) {
            return new Day(day.day(), day.made().stream().map(Made::from).toList(), Stock.from(day.stock()));
        }
    }

    /**
     * Units of a product made on the day.
     *
     * @param productId the catalog product
     * @param quantity units made
     * @param cost what they cost to make
     */
    public record Made(UUID productId, long quantity, long cost) {

        static Made from(ProductionInsights.Made made) {
            return new Made(made.productId(), made.quantity(), made.cost());
        }
    }
}
