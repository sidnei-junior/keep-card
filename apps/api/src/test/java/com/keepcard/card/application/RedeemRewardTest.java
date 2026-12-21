package com.keepcard.card.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import com.keepcard.card.application.CardFakes.InMemoryAccountDirectory;
import com.keepcard.card.application.CardFakes.InMemoryCards;
import com.keepcard.card.application.CardFakes.InMemoryCatalog;
import com.keepcard.card.application.CardFakes.InMemoryCustomers;
import com.keepcard.card.application.CardFakes.InMemoryLedger;
import com.keepcard.card.application.CardFakes.InMemoryPurchases;
import com.keepcard.card.application.CardFakes.InMemoryRedemptions;
import com.keepcard.card.application.PurchaseLines.Line;
import com.keepcard.card.domain.Customer;
import com.keepcard.card.domain.InsufficientStampsException;
import com.keepcard.catalog.CatalogProduct;
import java.time.Clock;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RedeemRewardTest {

    private final InMemoryCustomers customers = new InMemoryCustomers();
    private final InMemoryCards cards = new InMemoryCards();
    private final InMemoryLedger ledger = new InMemoryLedger();
    private final InMemoryRedemptions redemptions = new InMemoryRedemptions();
    private final InMemoryCatalog catalog = new InMemoryCatalog();
    private final InMemoryAccountDirectory accounts = new InMemoryAccountDirectory();
    private final Clock clock = Clock.fixed(CardFakes.NOW, ZoneOffset.UTC);
    private final CustomerCards customerCards = new CustomerCards(cards, ledger, redemptions);
    private final AccountStamps accountStamps = new AccountStamps(customers, customerCards);
    private final RegisterPurchase registerPurchase = new RegisterPurchase(
            customers, new InMemoryPurchases(), ledger, new PurchaseLines(catalog), customerCards, accounts, clock);
    private final RedeemReward redeemReward =
            new RedeemReward(customers, redemptions, accountStamps, catalog, accounts, clock);
    private final CancelRedemption cancelRedemption =
            new CancelRedemption(customers, redemptions, accountStamps, accounts, clock);
    private final ListRedemptions listRedemptions = new ListRedemptions(redemptions, customers, accounts);
    private final ListRewards listRewards = new ListRewards(customers, accountStamps, catalog);

    private final UUID accountId = UUID.randomUUID();
    private final Customer own = Customer.forAccount(accountId, "Isabel", CardFakes.NOW);
    private final Customer counter = Customer.anonymous("Isabel Balcão", CardFakes.NOW);
    private CatalogProduct ninho;
    private CatalogProduct picole;
    private CatalogProduct pote;

    @BeforeEach
    void setUp() {
        ninho = catalog.add("Dindin Ninho", 350, 100, true);
        picole = catalog.add("Picolé", 250, 0, 1050, true);
        pote = catalog.add("Pote", 2000, 0, 5000, true);
        catalog.add("Kiwi", 250, 0, 100, false);
        customers.save(counter);
        registerPurchase.handle(counter.id(), null, List.of(new Line(ninho.id(), 8)));
        customers.save(counter.linkTo(accountId, CardFakes.NOW));
        customers.save(own);
        registerPurchase.handle(own.id(), null, List.of(new Line(ninho.id(), 3)));
    }

    @Test
    void paysWithTheOldestCardsOfEveryCustomerOfTheAccount() {
        var outcome = redeemReward.handle(own.id(), picole.id());

        assertThat(outcome.redemption().redemption().productionCost()).isEqualTo(picole.productionCost());
        assertThat(outcome.redemption().redemption().parts())
                .extracting(part -> part.customerId().equals(counter.id()) ? "counter" : "own", part -> part.amount())
                .containsExactly(tuple("counter", 800), tuple("own", 250));
        assertThat(outcome.cards()).extracting(CardStamps::redeemed).containsExactly(800, 250);
        assertThat(listRedemptions.handle(own.id())).hasSize(1);
        assertThat(listRedemptions.handle(null)).hasSize(1);

        var rewards = listRewards.forCustomer(counter.id());
        assertThat(rewards.available()).isEqualTo(50);
        assertThat(rewards.rewards())
                .extracting(reward -> reward.product().name(), ListRewards.Reward::missing)
                .containsExactly(tuple("Picolé", 1000), tuple("Pote", 4950));
    }

    @Test
    void cancellingGivesTheStampsBack() {
        var redeemed = redeemReward.handle(own.id(), picole.id());
        var id = redeemed.redemption().redemption().id();

        var cancelled = cancelRedemption.handle(id);

        assertThat(cancelled.redemption().redemption().isActive()).isFalse();
        assertThat(cancelled.redemption().redemption().productionCost()).isEqualTo(picole.productionCost());
        assertThat(cancelled.cards()).extracting(CardStamps::redeemed).containsOnly(0);
        assertThat(listRewards.forAccount(accountId).available()).isEqualTo(1100);
        assertThatThrownBy(() -> cancelRedemption.handle(id)).isInstanceOf(RedemptionCancelledException.class);
        assertThatThrownBy(() -> cancelRedemption.handle(UUID.randomUUID()))
                .isInstanceOf(RedemptionNotFoundException.class);
    }

    @Test
    void refusesWhatCannotBeRedeemed() {
        var anonymous = Customer.anonymous("Sem Conta", CardFakes.NOW);
        customers.save(anonymous);

        assertThatThrownBy(() -> redeemReward.handle(own.id(), pote.id()))
                .isInstanceOf(InsufficientStampsException.class);
        assertThatThrownBy(() -> redeemReward.handle(own.id(), ninho.id()))
                .isInstanceOf(RewardUnavailableException.class);
        assertThatThrownBy(() -> redeemReward.handle(own.id(), UUID.randomUUID()))
                .isInstanceOf(RewardUnavailableException.class);
        assertThatThrownBy(() -> redeemReward.handle(anonymous.id(), picole.id()))
                .isInstanceOf(CustomerNotLinkedException.class);
        assertThatThrownBy(() -> redeemReward.handle(UUID.randomUUID(), picole.id()))
                .isInstanceOf(CustomerNotFoundException.class);
        assertThatThrownBy(() -> listRewards.forCustomer(anonymous.id()))
                .isInstanceOf(CustomerNotLinkedException.class);
        assertThat(redemptions.byId).isEmpty();
    }
}
