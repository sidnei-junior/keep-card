package com.keepcard.identity.infra;

import com.keepcard.identity.AccountRegistered;
import com.keepcard.identity.application.AccountEvents;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/** Publishes identity events as Spring application events, picked up by Spring Modulith listeners. */
@Component
public class SpringAccountEvents implements AccountEvents {

    private final ApplicationEventPublisher publisher;

    /**
     * Creates the publisher.
     *
     * @param publisher Spring event publisher
     */
    public SpringAccountEvents(ApplicationEventPublisher publisher) {
        this.publisher = publisher;
    }

    @Override
    public void registered(AccountRegistered event) {
        publisher.publishEvent(event);
    }
}
