package com.keepcard.card.application;

import com.keepcard.card.SalesLedger;
import com.keepcard.card.SoldUnits;
import java.time.LocalDate;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;

/** {@link SalesLedger} on top of the stored purchases. */
public class PurchaseSalesLedger implements SalesLedger {

    private final PurchaseRepository purchases;

    /**
     * Creates the ledger.
     *
     * @param purchases purchase storage
     */
    public PurchaseSalesLedger(PurchaseRepository purchases) {
        this.purchases = purchases;
    }

    @Override
    @Transactional(readOnly = true)
    public List<SoldUnits> soldBetween(LocalDate from, LocalDate to) {
        return purchases.findDailySales(from, to).stream()
                .map(sales -> new SoldUnits(sales.day(), sales.productId(), sales.quantity()))
                .toList();
    }
}
