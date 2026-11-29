# ADR 0004 — Authentication with API-issued JWTs and Google sign-in

- **Status:** Accepted
- **Date:** 2026-11-28

## Context

Three clients call the API: the Flutter customer app (Android and web), and the Next.js admin. Customers should be able to sign up with email and password or with their Google account. Store staff log in to the admin. Hosting must stay free or cheap, and there is no email provider yet.

## Options considered

| Criteria | JWT issued by the API | Server sessions (cookie) | External provider (Firebase Auth, Auth0, Keycloak) |
| --- | --- | --- | --- |
| Mobile app | Bearer token, simple | Cookies are awkward | SDKs available |
| Extra infrastructure | None | Session store or sticky sessions | External service or another server |
| Google sign-in | Verify the Google ID token, then issue our JWT | Same | Built in |
| Lock-in and cost | None | None | Vendor limits and pricing |

## Decision

- The API issues its own **JWT** (Spring Security OAuth2 resource server, HMAC-SHA256 key from configuration) with the account id as subject and the role as a claim.
- **Email and password** accounts store a BCrypt hash.
- **Google sign-in**: clients obtain a Google **ID token** and send it to `POST /api/auth/google`; the API verifies signature, issuer, audience and `email_verified`, then issues its JWT. An existing account with the same email is reused.
- The first **admin** account is created from `ADMIN_EMAIL` and `ADMIN_PASSWORD` at startup.
- The admin app keeps the JWT in an **httpOnly cookie** and calls the API from the server; the customer app keeps it in secure storage.
- No refresh tokens yet: tokens are long-lived for customers and shorter for admins, both configurable. Email verification and password reset come later, with an email provider.

## Consequences

- **Positive:** one mechanism for every client; no extra infrastructure; Google sign-in without a third-party auth service.
- **Negative:** revoking a token before it expires is not possible yet; the signing key must be kept secret and rotated manually.
- **Follow-up:** refresh tokens and revocation, email verification and password reset.
