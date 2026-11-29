package com.keepcard.identity.application;

import com.keepcard.identity.AccountRegistered;
import com.keepcard.identity.domain.Account;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

final class IdentityFakes {

    static final Instant NOW = Instant.parse("2026-11-28T12:00:00Z");

    private IdentityFakes() {}

    static final class InMemoryAccounts implements AccountRepository {

        private final Map<UUID, Account> byId = new HashMap<>();

        @Override
        public void save(Account account) {
            byId.put(account.id(), account);
        }

        @Override
        public Optional<Account> findByEmail(String email) {
            return byId.values().stream()
                    .filter(account -> account.email().equals(email))
                    .findFirst();
        }

        @Override
        public Optional<Account> findById(UUID id) {
            return Optional.ofNullable(byId.get(id));
        }

        @Override
        public Optional<Account> findByGoogleSubject(String googleSubject) {
            return byId.values().stream()
                    .filter(account -> googleSubject.equals(account.googleSubject()))
                    .findFirst();
        }

        int size() {
            return byId.size();
        }
    }

    static final class ReversingHasher implements PasswordHasher {

        @Override
        public String hash(String rawPassword) {
            return new StringBuilder(rawPassword).reverse().toString();
        }

        @Override
        public boolean matches(String rawPassword, String hash) {
            return hash(rawPassword).equals(hash);
        }
    }

    static final class FixedTokenIssuer implements TokenIssuer {

        @Override
        public IssuedToken issue(Account account) {
            return new IssuedToken("token-for-" + account.email(), NOW.plusSeconds(3600));
        }
    }

    static final class RecordingEvents implements AccountEvents {

        final List<AccountRegistered> registered = new ArrayList<>();

        @Override
        public void registered(AccountRegistered event) {
            registered.add(event);
        }
    }
}
