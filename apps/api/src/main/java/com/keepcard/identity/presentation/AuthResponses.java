package com.keepcard.identity.presentation;

import com.keepcard.identity.Role;
import com.keepcard.identity.application.Authentication;
import com.keepcard.identity.domain.Account;
import java.time.Instant;
import java.util.UUID;

/** Response bodies of the authentication endpoints. */
public final class AuthResponses {

    private AuthResponses() {}

    /**
     * Public view of an account.
     *
     * @param id account id
     * @param name display name
     * @param email email
     * @param role role
     */
    public record AccountResponse(UUID id, String name, String email, Role role) {

        /**
         * Maps a domain account.
         *
         * @param account the account
         * @return the response
         */
        public static AccountResponse from(Account account) {
            return new AccountResponse(account.id(), account.name(), account.email(), account.role());
        }
    }

    /**
     * A token for the client plus the account it belongs to.
     *
     * @param accessToken bearer token for the {@code Authorization} header
     * @param expiresAt when the token expires
     * @param account the authenticated account
     */
    public record AuthResponse(String accessToken, Instant expiresAt, AccountResponse account) {

        /**
         * Maps a use case result.
         *
         * @param authentication the result
         * @return the response
         */
        public static AuthResponse from(Authentication authentication) {
            return new AuthResponse(
                    authentication.token().value(),
                    authentication.token().expiresAt(),
                    AccountResponse.from(authentication.account()));
        }
    }
}
