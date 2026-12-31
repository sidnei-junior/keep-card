package com.keepcard.card.presentation;

import com.keepcard.card.application.Paged;
import com.keepcard.card.application.PurchaseWithCustomer;
import java.util.List;

/**
 * One page of purchases.
 *
 * @param purchases the purchases of the page, newest first; empty past the end
 * @param page the page number, starting at 1
 * @param size most purchases in a page
 * @param total how many purchases match, in every page
 */
public record PurchasePageResponse(List<PurchaseResponse> purchases, int page, int size, long total) {

    static PurchasePageResponse from(Paged<PurchaseWithCustomer> found, int page, int size) {
        return new PurchasePageResponse(
                found.items().stream().map(PurchaseResponse::from).toList(), page, size, found.total());
    }
}
