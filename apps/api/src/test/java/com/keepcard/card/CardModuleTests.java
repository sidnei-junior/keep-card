package com.keepcard.card;

import static org.assertj.core.api.Assertions.assertThat;

import com.keepcard.TestcontainersConfiguration;
import com.keepcard.card.application.CustomerRepository;
import com.keepcard.identity.AccountRegistered;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.modulith.test.Scenario;

@Tag("integration")
@ApplicationModuleTest
@Import(TestcontainersConfiguration.class)
class CardModuleTests {

    @Autowired
    private CustomerRepository customers;

    @Test
    void createsTheCustomerWhenAnAccountIsRegistered(Scenario scenario) {
        var accountId = UUID.randomUUID();

        scenario.publish(new AccountRegistered(accountId, "Ana", "ana@example.com"))
                .andWaitForStateChange(() -> customers.findById(accountId))
                .andVerify(customer -> {
                    assertThat(customer).isPresent();
                    assertThat(customer.get().name()).isEqualTo("Ana");
                    assertThat(customer.get().accountId()).isEqualTo(accountId);
                });
    }
}
