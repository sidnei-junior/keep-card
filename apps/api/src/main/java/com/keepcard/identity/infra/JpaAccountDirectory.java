package com.keepcard.identity.infra;

import com.keepcard.identity.AccountDirectory;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** {@link AccountDirectory} reading the {@code accounts} table. */
@Component
public class JpaAccountDirectory implements AccountDirectory {

    private final AccountJpaRepository jpa;

    /**
     * Creates the directory.
     *
     * @param jpa Spring Data repository
     */
    public JpaAccountDirectory(AccountJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, String> emailsOf(Collection<UUID> accountIds) {
        if (accountIds.isEmpty()) {
            return Map.of();
        }
        return jpa.findAllById(accountIds).stream()
                .map(AccountEntity::toDomain)
                .collect(Collectors.toMap(account -> account.id(), account -> account.email()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<UUID> searchByEmail(String query, int limit) {
        var escaped = query.strip()
                .toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return jpa.searchIdsByEmail("%" + escaped + "%", Limit.of(limit));
    }
}
