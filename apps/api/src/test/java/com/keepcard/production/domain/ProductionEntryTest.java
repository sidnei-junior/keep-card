package com.keepcard.production.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ProductionEntryTest {

    private static final LocalDate DAY = LocalDate.parse("2026-12-15");

    @Test
    void costsQuantityTimesUnitCostWithoutOverflow() {
        assertThat(new ProductionEntry(DAY, UUID.randomUUID(), ProductionEntry.MAX_QUANTITY, Integer.MAX_VALUE).cost())
                .isEqualTo((long) ProductionEntry.MAX_QUANTITY * Integer.MAX_VALUE);
    }

    @ParameterizedTest
    @CsvSource({"0, 300", "10000, 300", "1, -1"})
    void rejectsInvalidNumbers(int quantity, int unitCost) {
        var productId = UUID.randomUUID();

        assertThatThrownBy(() -> new ProductionEntry(DAY, productId, quantity, unitCost))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
