package com.keepcard.identity.infra;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** Spring Data access to {@link AccountEntity}. */
public interface AccountJpaRepository extends JpaRepository<AccountEntity, UUID> {

    /**
     * Finds an account by normalized email.
     *
     * @param email normalized email
     * @return the entity, if any
     */
    Optional<AccountEntity> findByEmail(String email);

    /**
     * Finds an account by its linked Google subject.
     *
     * @param googleSubject Google account id
     * @return the entity, if any
     */
    Optional<AccountEntity> findByGoogleSubject(String googleSubject);

    /**
     * Finds the ids of accounts whose email matches a LIKE pattern, in email order. Emails are stored lower-cased.
     *
     * @param pattern lower-cased pattern with {@code %} and {@code _} escaped by a backslash
     * @param limit most results
     * @return account ids
     */
    @Query("select a.id from AccountEntity a where a.email like :pattern escape '\\' order by a.email")
    List<UUID> searchIdsByEmail(String pattern, Limit limit);
}
