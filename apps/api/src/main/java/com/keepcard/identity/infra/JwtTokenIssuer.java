package com.keepcard.identity.infra;

import com.keepcard.identity.Role;
import com.keepcard.identity.application.IssuedToken;
import com.keepcard.identity.application.TokenIssuer;
import com.keepcard.identity.domain.Account;
import java.time.Clock;
import java.util.List;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

/** Issues HMAC-signed JWTs with the account id as subject and its role in the {@value #ROLES_CLAIM} claim. */
@Component
public class JwtTokenIssuer implements TokenIssuer {

    /** Issuer written in every token. */
    public static final String ISSUER = "keep-card";

    /** Claim holding the account roles. */
    public static final String ROLES_CLAIM = "roles";

    private final JwtEncoder encoder;
    private final AuthProperties properties;
    private final Clock clock;

    /**
     * Creates the issuer.
     *
     * @param encoder JWT encoder holding the signing key
     * @param properties token lifetimes
     * @param clock time source
     */
    public JwtTokenIssuer(JwtEncoder encoder, AuthProperties properties, Clock clock) {
        this.encoder = encoder;
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    public IssuedToken issue(Account account) {
        var now = clock.instant();
        var ttl = account.role() == Role.ADMIN ? properties.adminTokenTtl() : properties.customerTokenTtl();
        var expiresAt = now.plus(ttl);
        var claims = JwtClaimsSet.builder()
                .issuer(ISSUER)
                .subject(account.id().toString())
                .issuedAt(now)
                .expiresAt(expiresAt)
                .claim("email", account.email())
                .claim("name", account.name())
                .claim(ROLES_CLAIM, List.of(account.role().name()))
                .build();
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        var token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new IssuedToken(token, expiresAt);
    }
}
