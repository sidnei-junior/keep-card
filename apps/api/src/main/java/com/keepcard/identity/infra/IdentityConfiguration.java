package com.keepcard.identity.infra;

import com.keepcard.identity.application.AccountEvents;
import com.keepcard.identity.application.AccountRepository;
import com.keepcard.identity.application.EnsureAdmin;
import com.keepcard.identity.application.GetAccount;
import com.keepcard.identity.application.LogIn;
import com.keepcard.identity.application.PasswordHasher;
import com.keepcard.identity.application.SignUp;
import com.keepcard.identity.application.TokenIssuer;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Composition root of the identity module: wires use cases to their adapters. */
@Configuration(proxyBeanMethods = false)
public class IdentityConfiguration {

    @Bean
    SignUp signUp(
            AccountRepository accounts,
            PasswordHasher passwordHasher,
            TokenIssuer tokenIssuer,
            AccountEvents events,
            Clock clock) {
        return new SignUp(accounts, passwordHasher, tokenIssuer, events, clock);
    }

    @Bean
    LogIn logIn(AccountRepository accounts, PasswordHasher passwordHasher, TokenIssuer tokenIssuer) {
        return new LogIn(accounts, passwordHasher, tokenIssuer);
    }

    @Bean
    GetAccount getAccount(AccountRepository accounts) {
        return new GetAccount(accounts);
    }

    @Bean
    EnsureAdmin ensureAdmin(AccountRepository accounts, PasswordHasher passwordHasher, Clock clock) {
        return new EnsureAdmin(accounts, passwordHasher, clock);
    }
}
