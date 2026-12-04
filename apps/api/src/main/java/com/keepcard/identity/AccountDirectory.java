package com.keepcard.identity;

import java.util.Collection;
import java.util.List;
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

    /**
     * Finds accounts whose email contains the query, ignoring case.
     *
     * @param query part of the email, taken literally
     * @param limit most results
     * @return account ids in email order
     */
    List<UUID> searchByEmail(String query, int limit);
}
