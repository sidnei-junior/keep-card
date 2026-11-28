package com.keepcard.identity.infra;

import com.keepcard.identity.application.AccountRepository;
import com.keepcard.identity.domain.Account;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

/** {@link AccountRepository} backed by PostgreSQL through JPA. */
@Repository
public class JpaAccountRepository implements AccountRepository {

    private final AccountJpaRepository jpa;

    /**
     * Creates the repository.
     *
     * @param jpa Spring Data repository
     */
    public JpaAccountRepository(AccountJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public void save(Account account) {
        jpa.save(AccountEntity.from(account));
    }

    @Override
    public Optional<Account> findByEmail(String email) {
        return jpa.findByEmail(email).map(AccountEntity::toDomain);
    }

    @Override
    public Optional<Account> findByGoogleSubject(String googleSubject) {
        return jpa.findByGoogleSubject(googleSubject).map(AccountEntity::toDomain);
    }

    @Override
    public Optional<Account> findById(UUID id) {
        return jpa.findById(id).map(AccountEntity::toDomain);
    }
}
