package com.keepcard.identity.infra;

import com.keepcard.identity.Role;
import com.keepcard.identity.domain.Account;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** JPA mapping of the {@code accounts} table. */
@Entity
@Table(name = "accounts")
public class AccountEntity {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(name = "password_hash")
    private @Nullable String passwordHash;

    @Column(name = "google_subject", unique = true)
    private @Nullable String googleSubject;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    /** For JPA only. */
    @SuppressWarnings("NullAway.Init")
    protected AccountEntity() {}

    private AccountEntity(Account account) {
        this.id = account.id();
        this.name = account.name();
        this.email = account.email();
        this.passwordHash = account.passwordHash();
        this.googleSubject = account.googleSubject();
        this.role = account.role();
        this.createdAt = account.createdAt();
    }

    /**
     * Maps a domain account to an entity.
     *
     * @param account the account
     * @return the entity
     */
    public static AccountEntity from(Account account) {
        return new AccountEntity(account);
    }

    /**
     * Maps this entity back to the domain.
     *
     * @return the account
     */
    public Account toDomain() {
        return new Account(id, name, email, passwordHash, googleSubject, role, createdAt);
    }
}
