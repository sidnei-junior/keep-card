package com.keepcard.catalog;

import java.util.UUID;

/**
 * What other modules may read about a product: enough to price a purchase and credit its stamps.
 *
 * @param id product id
 * @param name current name
 * @param price current price in cents
 * @param stampValue stamps per unit, in hundredths of a stamp
 * @param active whether it can be added to new purchases
 */
public record CatalogProduct(UUID id, String name, int price, int stampValue, boolean active) {}
