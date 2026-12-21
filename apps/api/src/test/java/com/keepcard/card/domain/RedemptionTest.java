package com.keepcard.card.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class RedemptionTest {

    private static final Instant NOW = Instant.parse("2026-12-04T15:00:00Z");
    private static final UUID OLDEST = UUID.randomUUID();
    private static final UUID NEWEST = UUID.randomUUID();

    private static Redemption redeem(int cost, int oldest, int newest) {
        return Redemption.redeem(
                OLDEST,
                UUID.randomUUID(),
                "Picolé",
                cost,
                300,
                List.of(new Redemption.Balance(OLDEST, oldest), new Redemption.Balance(NEWEST, newest)),
                NOW);
    }

    @ParameterizedTest
    @CsvSource({
        "700, 1050, 300, 700, 0",
        "1050, 1050, 300, 1050, 0",
        "1200, 1050, 300, 1050, 150",
        "250, 0, 300, 0, 250",
        "300, -50, 300, 0, 300"
    })
    void takesStampsFromTheOldestCardsFirst(int cost, int oldest, int newest, int fromOldest, int fromNewest) {
        var redemption = redeem(cost, oldest, newest);

        assertThat(redemption.parts())
                .filteredOn(part -> part.customerId().equals(OLDEST))
                .extracting(Redemption.Part::amount)
                .isEqualTo(fromOldest == 0 ? List.of() : List.of(fromOldest));
        assertThat(redemption.parts())
                .filteredOn(part -> part.customerId().equals(NEWEST))
                .extracting(Redemption.Part::amount)
                .isEqualTo(fromNewest == 0 ? List.of() : List.of(fromNewest));
        assertThat(redemption.isActive()).isTrue();
    }

    @Test
    void refusesARewardTheBalanceDoesNotCover() {
        assertThatThrownBy(() -> redeem(1000, 650, 300))
                .isInstanceOfSatisfying(InsufficientStampsException.class, error -> {
                    assertThat(error.cost()).isEqualTo(1000);
                    assertThat(error.available()).isEqualTo(950);
                });
    }

    @Test
    void cancellingKeepsTheRedemptionAndCannotHappenTwice() {
        var cancelled = redeem(500, 1000, 0).cancel(NOW.plusSeconds(60));

        assertThat(cancelled.isActive()).isFalse();
        assertThat(cancelled.updatedAt()).isEqualTo(NOW.plusSeconds(60));
        assertThat(cancelled.parts()).hasSize(1);
        assertThatThrownBy(() -> cancelled.cancel(NOW)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void refusesANegativeProductionCost() {
        assertThatThrownBy(() -> new Redemption(
                        UUID.randomUUID(),
                        OLDEST,
                        UUID.randomUUID(),
                        "Picolé",
                        500,
                        -1,
                        List.of(new Redemption.Part(OLDEST, 500)),
                        Redemption.Status.ACTIVE,
                        NOW,
                        NOW))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void partsMustAddUpToTheCost() {
        assertThatThrownBy(() -> new Redemption(
                        UUID.randomUUID(),
                        OLDEST,
                        UUID.randomUUID(),
                        "Picolé",
                        500,
                        300,
                        List.of(new Redemption.Part(OLDEST, 400)),
                        Redemption.Status.ACTIVE,
                        NOW,
                        NOW))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
