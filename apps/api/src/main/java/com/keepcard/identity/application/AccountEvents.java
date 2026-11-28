package com.keepcard.identity.application;

import com.keepcard.identity.AccountRegistered;

/** Publishes identity events to other modules. */
public interface AccountEvents {

    /**
     * Publishes that a customer account was created.
     *
     * @param event the event
     */
    void registered(AccountRegistered event);
}
