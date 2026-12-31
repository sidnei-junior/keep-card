package com.keepcard.card.application;

import com.keepcard.card.domain.Purchase;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Stores purchases with their items. */
public interface PurchaseRepository {

    /**
     * Saves a new or changed purchase, replacing its items.
     *
     * @param purchase the purchase
     */
    void save(Purchase purchase);

    /**
     * Finds a purchase by id.
     *
     * @param id purchase id
     * @return the purchase, if any
     */
    Optional<Purchase> findById(UUID id);

    /**
     * Finds who made a purchase without loading it.
     *
     * @param id purchase id
     * @return the buyer's id, if the purchase exists
     */
    Optional<UUID> findCustomerOf(UUID id);

    /**
     * Lists the purchases of one customer, newest first (by day, then registration time).
     *
     * @param customerId the buyer
     * @return the purchases, cancelled ones included
     */
    List<Purchase> findByCustomer(UUID customerId);

    /**
     * Lists the latest purchases of every customer, newest first.
     *
     * @param limit most results
     * @return the purchases, cancelled ones included
     */
    List<Purchase> findRecent(int limit);

    /**
     * Lists every active purchase whose payment was not checked yet, however old, newest first.
     *
     * @return the unchecked purchases, cancelled ones left out
     */
    List<Purchase> findUnchecked();

    /**
     * Lists the latest active purchases checked as paid, newest first.
     *
     * @param limit most results
     * @return the paid purchases, cancelled ones left out
     */
    List<Purchase> findRecentPaid(int limit);

    /**
     * Lists one page of the purchases that match a filter, newest first (by day, then registration time).
     *
     * @param filter which purchases
     * @param page the page number, starting at 1
     * @param size most purchases in the page
     * @return the page and how many purchases match
     */
    Paged<Purchase> findPage(PurchaseFilter filter, int page, int size);

    /**
     * Sums what each product sold on each day, ignoring cancelled purchases.
     *
     * @param from first day
     * @param to last day, included
     * @return one entry per day and product with sales, oldest day first
     */
    List<DailySales> findDailySales(LocalDate from, LocalDate to);
}
