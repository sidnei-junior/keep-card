package com.keepcard.catalog.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.keepcard.catalog.ProductColor;
import java.time.Instant;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class ProductTest {

    private static final Instant NOW = Instant.parse("2026-11-30T12:00:00Z");
    private static final Instant LATER = NOW.plusSeconds(60);

    @Test
    void createsWithTrimmedNameAndSameTimes() {
        var product =
                Product.create(new Product.Details("  Dindin Uva ", 300, 100, null, true, ProductColor.PINK, 300), NOW);

        assertThat(product.details().name()).isEqualTo("Dindin Uva");
        assertThat(product.createdAt()).isEqualTo(NOW);
        assertThat(product.updatedAt()).isEqualTo(NOW);
    }

    @Test
    void updateKeepsIdAndCreationTime() {
        var product =
                Product.create(new Product.Details("Dindin Uva", 300, 100, null, true, ProductColor.PINK, 300), NOW);

        var updated = product.update(
                new Product.Details("Dindin Morango", 350, 100, 1000, false, ProductColor.PINK, 300), LATER);

        assertThat(updated.id()).isEqualTo(product.id());
        assertThat(updated.createdAt()).isEqualTo(NOW);
        assertThat(updated.updatedAt()).isEqualTo(LATER);
        assertThat(updated.details().name()).isEqualTo("Dindin Morango");
    }

    @ParameterizedTest
    @CsvSource(
            nullValues = "null",
            value = {"1000, true, true", "1000, false, false", "null, true, false"})
    void isRedeemableWhenActiveWithRewardCost(@Nullable Integer rewardCost, boolean active, boolean redeemable) {
        var product = Product.create(
                new Product.Details("Dindin Uva", 300, 100, rewardCost, active, ProductColor.PINK, 300), NOW);

        assertThat(product.isRedeemable()).isEqualTo(redeemable);
    }

    @Test
    void acceptsFreeProductsThatEarnNoStamps() {
        assertThat(new Product.Details("Copo de água", 0, 0, null, true, ProductColor.PINK, 300).stampValue())
                .isZero();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void rejectsBlankNames(String name) {
        assertThatThrownBy(() -> new Product.Details(name, 300, 100, null, true, ProductColor.PINK, 300))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsNamesThatAreTooLong() {
        var name = "x".repeat(Product.MAX_NAME_LENGTH + 1);

        assertThatThrownBy(() -> new Product.Details(name, 300, 100, null, true, ProductColor.PINK, 300))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @CsvSource(
            nullValues = "null",
            value = {
                "-1, 100, null",
                "300, -1, null",
                "300, 100, 0",
                "300, 100, -100",
                "300, 70, null",
                "300, 100, 1050"
            })
    void rejectsInvalidNumbers(int price, int stampValue, @Nullable Integer rewardCost) {
        assertThatThrownBy(() ->
                        new Product.Details("Dindin Uva", price, stampValue, rewardCost, true, ProductColor.PINK, 300))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsANegativeProductionCost() {
        assertThatThrownBy(() -> new Product.Details("Dindin Uva", 300, 100, null, true, ProductColor.PINK, -1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void acceptsAFreeProduction() {
        assertThat(new Product.Details("Dindin Uva", 300, 100, null, true, ProductColor.PINK, 0).productionCost())
                .isZero();
    }

    @Test
    void nameKeyIgnoresCaseAndSpaces() {
        assertThat(Product.nameKey(" Dindin UVA ")).isEqualTo(Product.nameKey("dindin uva"));
    }
}
