package com.keepcard.card.application;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

/**
 * Sales of one month, without cancelled purchases.
 *
 * @param month the month
 * @param total everything sold in the month
 * @param products sales per product, most units first
 * @param days sales per day and product, oldest first; days without sales are left out
 * @param previous the same period of the month before, to compare with
 */
public record SalesSummary(
        YearMonth month, Totals total, List<ProductSales> products, List<DailySales> days, PreviousPeriod previous) {

    /** Copies the lists. */
    public SalesSummary {
        products = List.copyOf(products);
        days = List.copyOf(days);
    }

    /**
     * Units and money.
     *
     * @param quantity units sold
     * @param revenue amount paid in cents
     */
    public record Totals(long quantity, long revenue) {

        static Totals of(List<DailySales> sales) {
            return new Totals(
                    sales.stream().mapToLong(DailySales::quantity).sum(),
                    sales.stream().mapToLong(DailySales::revenue).sum());
        }
    }

    /**
     * A product's sales in the month.
     *
     * @param productId the catalog product
     * @param name current name, even when it was sold under another one
     * @param total units and money
     */
    public record ProductSales(UUID productId, String name, Totals total) {}

    /**
     * The days of the previous month the summary is compared with.
     *
     * @param from first day of that month
     * @param to last compared day: the end of the month, or today's day number while the summarized month is running
     * @param total everything sold in the period
     */
    public record PreviousPeriod(LocalDate from, LocalDate to, Totals total) {}
}
