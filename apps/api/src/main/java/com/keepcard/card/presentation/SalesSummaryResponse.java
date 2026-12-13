package com.keepcard.card.presentation;

import com.keepcard.card.application.DailySales;
import com.keepcard.card.application.SalesSummary;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Admin view of a month of sales. Money is in cents.
 *
 * @param month the month, such as {@code 2026-12}
 * @param quantity units sold
 * @param revenue amount paid
 * @param products sales per product, most units first
 * @param days days with sales, oldest first
 * @param previous the same period of the month before
 */
public record SalesSummaryResponse(
        YearMonth month, long quantity, long revenue, List<ProductTotal> products, List<Day> days, Previous previous) {

    /**
     * A product's sales in the month.
     *
     * @param productId the catalog product
     * @param name current name
     * @param quantity units sold
     * @param revenue amount paid
     */
    public record ProductTotal(UUID productId, String name, long quantity, long revenue) {}

    /**
     * One day with sales.
     *
     * @param day the day
     * @param sales one entry per product sold
     */
    public record Day(LocalDate day, List<Sale> sales) {}

    /**
     * What a product sold on a day.
     *
     * @param productId the catalog product
     * @param quantity units sold
     * @param revenue amount paid
     */
    public record Sale(UUID productId, long quantity, long revenue) {

        static Sale from(DailySales sales) {
            return new Sale(sales.productId(), sales.quantity(), sales.revenue());
        }
    }

    /**
     * The period to compare with.
     *
     * @param from first day
     * @param to last day
     * @param quantity units sold
     * @param revenue amount paid
     */
    public record Previous(LocalDate from, LocalDate to, long quantity, long revenue) {}

    /**
     * Maps a summary, grouping its sales by day.
     *
     * @param summary the month
     * @return the response
     */
    public static SalesSummaryResponse from(SalesSummary summary) {
        var previous = summary.previous();
        return new SalesSummaryResponse(
                summary.month(),
                summary.total().quantity(),
                summary.total().revenue(),
                summary.products().stream()
                        .map(product -> new ProductTotal(
                                product.productId(),
                                product.name(),
                                product.total().quantity(),
                                product.total().revenue()))
                        .toList(),
                summary.days().stream()
                        .collect(Collectors.groupingBy(
                                DailySales::day, TreeMap::new, Collectors.mapping(Sale::from, Collectors.toList())))
                        .entrySet()
                        .stream()
                        .map(entry -> new Day(entry.getKey(), entry.getValue()))
                        .toList(),
                new Previous(
                        previous.from(),
                        previous.to(),
                        previous.total().quantity(),
                        previous.total().revenue()));
    }
}
