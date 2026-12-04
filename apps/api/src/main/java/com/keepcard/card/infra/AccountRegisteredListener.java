package com.keepcard.card.infra;

import com.keepcard.card.application.CreateAccountCustomer;
import com.keepcard.identity.AccountRegistered;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/**
 * Creates the customer of each new account. Runs asynchronously after the sign-up transaction commits; Spring
 * Modulith's event publication registry keeps the event until this listener succeeds.
 */
@Component
public class AccountRegisteredListener {

    private final CreateAccountCustomer createAccountCustomer;

    /**
     * Creates the listener.
     *
     * @param createAccountCustomer the use case
     */
    public AccountRegisteredListener(CreateAccountCustomer createAccountCustomer) {
        this.createAccountCustomer = createAccountCustomer;
    }

    /**
     * Handles a sign-up.
     *
     * @param event the identity event
     */
    @ApplicationModuleListener
    public void on(AccountRegistered event) {
        createAccountCustomer.handle(event.accountId(), event.name(), event.phone());
    }
}
