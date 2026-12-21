package com.keepcard.card.application;

import com.keepcard.card.RedeemedUnits;
import com.keepcard.card.SalesLedger;
import com.keepcard.card.SoldUnits;
import com.keepcard.card.domain.Purchase;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.transaction.annotation.Transactional;

/** {@link SalesLedger} on top of the stored purchases and redemptions. */
public class PurchaseSalesLedger implements SalesLedger {

    private final PurchaseRepository purchases;
    private final RedemptionRepository redemptions;

    /**
     * Creates the ledger.
     *
     * @param purchases purchase storage
     * @param redemptions redemption storage
     */
    public PurchaseSalesLedger(PurchaseRepository purchases, RedemptionRepository redemptions) {
        this.purchases = purchases;
        this.redemptions = redemptions;
    }

    @Override
    @Transactional(readOnly = true)
    public List<SoldUnits> soldBetween(LocalDate from, LocalDate to) {
        return purchases.findDailySales(from, to).stream()
                .map(sales -> new SoldUnits(sales.day(), sales.productId(), sales.quantity()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<RedeemedUnits> redeemedBetween(LocalDate from, LocalDate to) {
        var start = from.atStartOfDay(Purchase.STORE_ZONE).toInstant();
        var end = to.plusDays(1).atStartOfDay(Purchase.STORE_ZONE).toInstant();
        record Key(LocalDate day, UUID productId) {}
        return redemptions.findActiveBetween(start, end).stream()
                .collect(Collectors.groupingBy(
                        product -> new Key(
                                LocalDate.ofInstant(product.redeemedAt(), Purchase.STORE_ZONE), product.productId()),
                        Collectors.toList()))
                .entrySet()
                .stream()
                .map(entry -> new RedeemedUnits(
                        entry.getKey().day(),
                        entry.getKey().productId(),
                        entry.getValue().size(),
                        entry.getValue().stream()
                                .mapToLong(RedeemedProduct::productionCost)
                                .sum()))
                .sorted(Comparator.comparing(RedeemedUnits::day).thenComparing(RedeemedUnits::productId))
                .toList();
    }
}
