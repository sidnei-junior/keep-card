package com.keepcard.card.infra;

import com.keepcard.card.SalesLedger;
import com.keepcard.card.application.AccountStamps;
import com.keepcard.card.application.CancelRedemption;
import com.keepcard.card.application.CardRepository;
import com.keepcard.card.application.ChangePurchase;
import com.keepcard.card.application.CheckPayment;
import com.keepcard.card.application.CreateAccountCustomer;
import com.keepcard.card.application.CustomerCards;
import com.keepcard.card.application.CustomerRepository;
import com.keepcard.card.application.GetAccountCustomer;
import com.keepcard.card.application.IssueCard;
import com.keepcard.card.application.LinkCustomer;
import com.keepcard.card.application.ListCards;
import com.keepcard.card.application.ListMyCards;
import com.keepcard.card.application.ListPurchases;
import com.keepcard.card.application.ListRedemptions;
import com.keepcard.card.application.ListRewards;
import com.keepcard.card.application.PurchaseLines;
import com.keepcard.card.application.PurchaseRepository;
import com.keepcard.card.application.PurchaseSalesLedger;
import com.keepcard.card.application.RedeemReward;
import com.keepcard.card.application.RedemptionRepository;
import com.keepcard.card.application.RegisterPurchase;
import com.keepcard.card.application.SearchCustomers;
import com.keepcard.card.application.StampLedger;
import com.keepcard.card.application.SummarizeSales;
import com.keepcard.catalog.ProductCatalog;
import com.keepcard.identity.AccountDirectory;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Composition root of the card module: wires use cases to their adapters. */
@Configuration(proxyBeanMethods = false)
public class CardConfiguration {

    @Bean
    CreateAccountCustomer createAccountCustomer(CustomerRepository customers, Clock clock) {
        return new CreateAccountCustomer(customers, clock);
    }

    @Bean
    GetAccountCustomer getAccountCustomer(CustomerRepository customers) {
        return new GetAccountCustomer(customers);
    }

    @Bean
    IssueCard issueCard(CardRepository cards, CustomerRepository customers, AccountDirectory accounts, Clock clock) {
        return new IssueCard(cards, customers, accounts, clock);
    }

    @Bean
    LinkCustomer linkCustomer(CustomerRepository customers, AccountDirectory accounts, Clock clock) {
        return new LinkCustomer(customers, accounts, clock);
    }

    @Bean
    ListCards listCards(
            CardRepository cards,
            CustomerRepository customers,
            AccountDirectory accounts,
            CustomerCards customerCards) {
        return new ListCards(cards, customers, accounts, customerCards);
    }

    @Bean
    ListMyCards listMyCards(CardRepository cards, CustomerRepository customers, CustomerCards customerCards) {
        return new ListMyCards(cards, customers, customerCards);
    }

    @Bean
    SearchCustomers searchCustomers(CustomerRepository customers, CardRepository cards, AccountDirectory accounts) {
        return new SearchCustomers(customers, cards, accounts);
    }

    @Bean
    PurchaseLines purchaseLines(ProductCatalog catalog) {
        return new PurchaseLines(catalog);
    }

    @Bean
    CustomerCards customerCards(CardRepository cards, StampLedger ledger, RedemptionRepository redemptions) {
        return new CustomerCards(cards, ledger, redemptions);
    }

    @Bean
    RegisterPurchase registerPurchase(
            CustomerRepository customers,
            PurchaseRepository purchases,
            StampLedger ledger,
            PurchaseLines lines,
            CustomerCards customerCards,
            AccountDirectory accounts,
            Clock clock) {
        return new RegisterPurchase(customers, purchases, ledger, lines, customerCards, accounts, clock);
    }

    @Bean
    AccountStamps accountStamps(CustomerRepository customers, CustomerCards customerCards) {
        return new AccountStamps(customers, customerCards);
    }

    @Bean
    RedeemReward redeemReward(
            CustomerRepository customers,
            RedemptionRepository redemptions,
            AccountStamps accountStamps,
            ProductCatalog catalog,
            AccountDirectory accounts,
            Clock clock) {
        return new RedeemReward(customers, redemptions, accountStamps, catalog, accounts, clock);
    }

    @Bean
    CancelRedemption cancelRedemption(
            CustomerRepository customers,
            RedemptionRepository redemptions,
            AccountStamps accountStamps,
            AccountDirectory accounts,
            Clock clock) {
        return new CancelRedemption(customers, redemptions, accountStamps, accounts, clock);
    }

    @Bean
    ListRedemptions listRedemptions(
            RedemptionRepository redemptions, CustomerRepository customers, AccountDirectory accounts) {
        return new ListRedemptions(redemptions, customers, accounts);
    }

    @Bean
    ListRewards listRewards(CustomerRepository customers, AccountStamps accountStamps, ProductCatalog catalog) {
        return new ListRewards(customers, accountStamps, catalog);
    }

    @Bean
    ListPurchases listPurchases(PurchaseRepository purchases, CustomerRepository customers, AccountDirectory accounts) {
        return new ListPurchases(purchases, customers, accounts);
    }

    @Bean
    SummarizeSales summarizeSales(PurchaseRepository purchases, ProductCatalog catalog, Clock clock) {
        return new SummarizeSales(purchases, catalog, clock);
    }

    @Bean
    SalesLedger salesLedger(PurchaseRepository purchases, RedemptionRepository redemptions) {
        return new PurchaseSalesLedger(purchases, redemptions);
    }

    @Bean
    ChangePurchase changePurchase(
            CustomerRepository customers,
            PurchaseRepository purchases,
            StampLedger ledger,
            PurchaseLines lines,
            CustomerCards customerCards,
            AccountDirectory accounts,
            Clock clock) {
        return new ChangePurchase(customers, purchases, ledger, lines, customerCards, accounts, clock);
    }

    @Bean
    CheckPayment checkPayment(
            CustomerRepository customers, PurchaseRepository purchases, AccountDirectory accounts, Clock clock) {
        return new CheckPayment(customers, purchases, accounts, clock);
    }
}
