package com.keepcard.card;

import static org.assertj.core.api.Assertions.assertThat;

import com.keepcard.TestcontainersConfiguration;
import com.keepcard.card.application.CardRepository;
import com.keepcard.card.application.CustomerRepository;
import com.keepcard.card.application.IssueCard;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@Tag("integration")
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class CardPersistenceTests {

    @Autowired
    private IssueCard issueCard;

    @Autowired
    private CardRepository cards;

    @Autowired
    private CustomerRepository customers;

    @Test
    void issuedCardsGetIncreasingNumbersAndAreStoredWithTheirCustomer() {
        var first = issueCard.toNewCustomer("Bia", null);
        var second = issueCard.toCustomer(first.owner().customer().id());

        assertThat(second.card().number()).isGreaterThan(first.card().number());
        assertThat(customers.findById(first.owner().customer().id()))
                .contains(first.owner().customer());
        assertThat(cards.findAll()).contains(first.card(), second.card());
        assertThat(cards.findAll().indexOf(second.card()))
                .isLessThan(cards.findAll().indexOf(first.card()));
    }
}
