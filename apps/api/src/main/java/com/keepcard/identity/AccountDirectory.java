package com.keepcard.identity;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;

/** Read-only view of accounts for other modules, which store only account ids. */
public interface AccountDirectory {

    /**
     * Looks up the emails of several accounts in one query.
     *
     * @param accountIds account ids
     * @return email per id; ids of accounts that do not exist are left out
     */
    Map<UUID, String> emailsOf(Collection<UUID> accountIds);
}
