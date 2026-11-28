package com.keepcard.identity.infra;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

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
}
