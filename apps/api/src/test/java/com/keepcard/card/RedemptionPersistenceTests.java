package com.keepcard.card;

import static org.assertj.core.api.Assertions.assertThat;

import com.keepcard.TestcontainersConfiguration;
import com.keepcard.card.application.IssueCard;
import com.keepcard.card.application.RedemptionRepository;
import com.keepcard.card.domain.Redemption;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@Tag("integration")
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class RedemptionPersistenceTests {

    private static final Instant NOW = Instant.now().truncatedTo(ChronoUnit.MICROS);

    @Autowired
    private IssueCard issueCard;

    @Autowired
    private RedemptionRepository redemptions;

    @Autowired
    private SalesLedger salesLedger;

    private UUID newCustomer(String name) {
        return issueCard.toNewCustomer(name, null).owner().customer().id();
    }

    @Test
    void storesPartsAndSumsOnlyActiveRedemptions() {
        var ana = newCustomer("Resgate Ana");
        var bia = newCustomer("Resgate Bia");
        var balances = List.of(new Redemption.Balance(ana, 1000), new Redemption.Balance(bia, 900));
        var older = Redemption.redeem(ana, UUID.randomUUID(), "Picolé", 1250, 300, balances, NOW);
        var newer = Redemption.redeem(ana, UUID.randomUUID(), "Pote", 300, 300, balances, NOW.plusSeconds(1));
        redemptions.save(older);
        redemptions.save(newer);

        assertThat(redemptions.findById(older.id())).contains(older);
        assertThat(redemptions.findCustomerOf(older.id())).contains(ana);
        assertThat(redemptions.redeemedBy(List.of(ana, bia)))
                .containsEntry(ana, 1300)
                .containsEntry(bia, 250);
        assertThat(redemptions.findByCustomers(List.of(ana))).containsExactly(newer, older);
        assertThat(redemptions.findRecent(1)).hasSize(1);

        var cancelled = newer.cancel(NOW.plusSeconds(2));
        redemptions.save(cancelled);

        assertThat(redemptions.findById(newer.id())).contains(cancelled);
        assertThat(redemptions.redeemedBy(List.of(ana, bia, UUID.randomUUID())))
                .containsEntry(ana, 1000)
                .containsEntry(bia, 250)
                .hasSize(3);
    }

    @Test
    void tellsOtherModulesWhatWasRedeemedPerStoreDayAndProduct() {
        var ana = newCustomer("Resgate Ledger");
        var balances = List.of(new Redemption.Balance(ana, 10_000));
        var reward = UUID.randomUUID();
        var day = LocalDate.parse("2031-04-10");
        var lateNight = Instant.parse("2031-04-11T02:30:00Z");
        redemptions.save(
                Redemption.redeem(ana, reward, "Picolé", 100, 300, balances, Instant.parse("2031-04-10T15:00:00Z")));
        redemptions.save(Redemption.redeem(ana, reward, "Picolé", 100, 300, balances, lateNight));
        redemptions.save(Redemption.redeem(ana, reward, "Picolé", 100, 300, balances, lateNight.plusSeconds(3600))
                .cancel(lateNight));

        assertThat(salesLedger.redeemedBetween(day, day.plusDays(1)))
                .filteredOn(units -> units.productId().equals(reward))
                .containsExactly(new RedeemedUnits(day, reward, 2, 600));
    }
}
