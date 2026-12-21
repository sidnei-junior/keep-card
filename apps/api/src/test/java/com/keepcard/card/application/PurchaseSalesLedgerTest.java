package com.keepcard.card.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.keepcard.card.RedeemedUnits;
import com.keepcard.card.SoldUnits;
import com.keepcard.card.application.CardFakes.InMemoryPurchases;
import com.keepcard.card.application.CardFakes.InMemoryRedemptions;
import com.keepcard.card.domain.Purchase;
import com.keepcard.card.domain.PurchaseItem;
import com.keepcard.card.domain.Redemption;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PurchaseSalesLedgerTest {

    private static final UUID NUTELLA = UUID.randomUUID();
    private static final UUID UVA = UUID.randomUUID();

    private final InMemoryPurchases purchases = new InMemoryPurchases();
    private final InMemoryRedemptions redemptions = new InMemoryRedemptions();
    private final PurchaseSalesLedger ledger = new PurchaseSalesLedger(purchases, redemptions);

    private Purchase buy(String day, UUID productId, int quantity) {
        var item = new PurchaseItem(productId, "Dindin", 600, 100, quantity);
        var purchase = Purchase.register(UUID.randomUUID(), LocalDate.parse(day), List.of(item), CardFakes.NOW);
        purchases.save(purchase);
        return purchase;
    }

    private Redemption redeem(String instant, UUID productId) {
        var customerId = UUID.randomUUID();
        var redemption = Redemption.redeem(
                customerId,
                productId,
                "Dindin",
                1000,
                300,
                List.of(new Redemption.Balance(customerId, 1000)),
                Instant.parse(instant));
        redemptions.save(redemption);
        return redemption;
    }

    @Test
    void sumsUnitsPerDayAndProductWithinThePeriodWithoutCancelledPurchases() {
        buy("2026-11-30", NUTELLA, 9);
        buy("2026-12-01", NUTELLA, 2);
        buy("2026-12-01", NUTELLA, 1);
        buy("2026-12-03", UVA, 4);
        purchases.save(buy("2026-12-03", UVA, 50).cancel(CardFakes.NOW));
        buy("2026-12-04", UVA, 9);

        var sold = ledger.soldBetween(LocalDate.parse("2026-12-01"), LocalDate.parse("2026-12-03"));

        assertThat(sold)
                .containsExactly(
                        new SoldUnits(LocalDate.parse("2026-12-01"), NUTELLA, 3),
                        new SoldUnits(LocalDate.parse("2026-12-03"), UVA, 4));
    }

    @Test
    void countsRedeemedUnitsPerStoreDayAndProductWithoutCancelledRedemptions() {
        redeem("2026-12-01T02:59:59Z", NUTELLA);
        redeem("2026-12-01T03:00:00Z", UVA);
        redeem("2026-12-01T20:00:00Z", UVA);
        redeem("2026-12-03T12:00:00Z", NUTELLA);
        redemptions.save(redeem("2026-12-03T12:00:00Z", UVA).cancel(CardFakes.NOW));
        redeem("2026-12-04T03:00:00Z", UVA);

        var redeemed = ledger.redeemedBetween(LocalDate.parse("2026-12-01"), LocalDate.parse("2026-12-03"));

        assertThat(redeemed)
                .containsExactly(
                        new RedeemedUnits(LocalDate.parse("2026-12-01"), UVA, 2, 600),
                        new RedeemedUnits(LocalDate.parse("2026-12-03"), NUTELLA, 1, 300));
    }
}
