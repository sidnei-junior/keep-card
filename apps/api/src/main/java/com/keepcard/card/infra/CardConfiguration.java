package com.keepcard.card.infra;

import com.keepcard.card.application.CardRepository;
import com.keepcard.card.application.CreateAccountCustomer;
import com.keepcard.card.application.CustomerRepository;
import com.keepcard.card.application.GetAccountCustomer;
import com.keepcard.card.application.IssueCard;
import com.keepcard.card.application.LinkCustomer;
import com.keepcard.card.application.ListCards;
import com.keepcard.card.application.ListMyCards;
import com.keepcard.card.application.SearchCustomers;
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
    ListCards listCards(CardRepository cards, CustomerRepository customers, AccountDirectory accounts) {
        return new ListCards(cards, customers, accounts);
    }

    @Bean
    ListMyCards listMyCards(CardRepository cards, CustomerRepository customers) {
        return new ListMyCards(cards, customers);
    }

    @Bean
    SearchCustomers searchCustomers(CustomerRepository customers, AccountDirectory accounts) {
        return new SearchCustomers(customers, accounts);
    }
}
