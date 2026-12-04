package com.keepcard.card.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PurchaseTest {

    private static final Instant NOW = Instant.parse("2026-12-04T15:00:00Z");
    private static final LocalDate TODAY = LocalDate.parse("2026-12-04");
    private static final UUID CUSTOMER = UUID.randomUUID();

    private static PurchaseItem item(String name, int price, int stampValue, int quantity) {
        return new PurchaseItem(UUID.randomUUID(), name, price, stampValue, quantity);
    }

    @Test
    void sumsStampsAndTotalOfItsLines() {
        var purchase = Purchase.register(
                CUSTOMER, TODAY, List.of(item("Dindin Uva", 300, 70, 3), item("Dindin Ninho", 350, 100, 1)), NOW);

        assertThat(purchase.stamps()).isEqualTo(310);
        assertThat(purchase.total()).isEqualTo(1250);
        assertThat(purchase.isActive()).isTrue();
        assertThat(purchase.createdAt()).isEqualTo(NOW);
    }

    @Test
    void rejectsEmptyPurchasesAndRepeatedProducts() {
        var uva = item("Dindin Uva", 300, 70, 1);
        var tooMany = IntStream.range(0, Purchase.MAX_ITEMS + 1)
                .mapToObj(index -> item("P" + index, 100, 10, 1))
                .toList();

        assertThatThrownBy(() -> Purchase.register(CUSTOMER, TODAY, List.of(), NOW))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Purchase.register(CUSTOMER, TODAY, tooMany, NOW))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Purchase.register(CUSTOMER, TODAY, Collections.nCopies(2, uva), NOW))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, PurchaseItem.MAX_QUANTITY + 1})
    void rejectsQuantitiesOutOfRange(int quantity) {
        assertThatThrownBy(() -> item("Dindin Uva", 300, 70, quantity)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void editsKeepIdentityAndCancellationsAreFinal() {
        var purchase = Purchase.register(CUSTOMER, TODAY, List.of(item("Dindin Uva", 300, 70, 1)), NOW);
        var later = NOW.plusSeconds(60);

        var edited = purchase.edit(TODAY.minusDays(1), List.of(item("Dindin Ninho", 350, 100, 2)), later);
        var cancelled = edited.cancel(later);

        assertThat(edited.id()).isEqualTo(purchase.id());
        assertThat(edited.purchasedOn()).isEqualTo(TODAY.minusDays(1));
        assertThat(edited.stamps()).isEqualTo(200);
        assertThat(edited.updatedAt()).isEqualTo(later);
        assertThat(cancelled.isActive()).isFalse();
        assertThatThrownBy(() -> cancelled.cancel(later)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> cancelled.edit(TODAY, cancelled.items(), later))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void ledgerEntriesCreditAndReverseThePurchaseStamps() {
        var purchase = Purchase.register(CUSTOMER, TODAY, List.of(item("Dindin Uva", 300, 70, 3)), NOW);

        var credit = StampEntry.credit(purchase, NOW);
        var reversal = StampEntry.reversal(purchase, NOW);

        assertThat(credit.amount()).isEqualTo(210);
        assertThat(credit.kind()).isEqualTo(StampEntry.Kind.CREDIT);
        assertThat(reversal.amount()).isEqualTo(-210);
        assertThat(reversal.purchaseId()).isEqualTo(purchase.id());
        assertThatThrownBy(() ->
                        new StampEntry(UUID.randomUUID(), CUSTOMER, purchase.id(), StampEntry.Kind.CREDIT, -1, NOW))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
