# api

keep-card backend: a Spring Boot **modular monolith** built with [Spring Modulith](https://spring.io/projects/spring-modulith). See [docs/architecture](../../docs/architecture/README.md) and [ADR 0002](../../docs/adr/0002-modular-monolith.md).

## Stack

| What | Choice |
| --- | --- |
| Language | Java 25 |
| Framework | Spring Boot 4.2, Spring Modulith 2.2 |
| Build | Gradle (Kotlin DSL) via the wrapper (`gradlew`) |
| Database | PostgreSQL 18, migrations with Flyway (`src/main/resources/db/migration`) |
| Tests | JUnit 5, Testcontainers |

## Requirements

- JDK 25 — Windows: `winget install EclipseAdoptium.Temurin.25.JDK`
- Docker Desktop running (local PostgreSQL and Testcontainers)

Gradle itself does not need to be installed; `./gradlew` downloads it.

## Running

From the repository root, start PostgreSQL:

```bash
docker compose up -d
```

Then, from this folder (`apps/api`):

```bash
./gradlew bootRun
```

Or, without docker compose, against a throwaway Testcontainers PostgreSQL:

```bash
./gradlew bootTestRun
```

Check it at http://localhost:8080/actuator/health.

### Container image

The [Dockerfile](./Dockerfile) builds the boot jar with JDK 25 and runs it on JRE 25 as a non-root user, with the jar split into layers so dependency layers are reused between releases. Build dependencies are downloaded in their own layer (`downloadDependencies`) and the jar is built offline, so a code-only change does not touch Maven Central when that layer is cached. The JVM uses 75% of the container memory limit and the serial GC; the API fits in a 768 MB container (about 300 MB used at idle). The health check calls `/actuator/health/readiness`.

```bash
docker build -t keepcard-api .
docker run --rm -p 8080:8080 -m 768m \
  -e DATABASE_URL=jdbc:postgresql://host.docker.internal:5432/keepcard \
  -e JWT_SECRET=<at least 32 bytes> \
  keepcard-api
```

## Configuration

| Variable | Default | Description |
| --- | --- | --- |
| `DATABASE_URL` | `jdbc:postgresql://localhost:5432/keepcard` | JDBC URL |
| `DATABASE_USERNAME` | `keepcard` | Database user |
| `DATABASE_PASSWORD` | `keepcard` | Database password |
| `CORS_ALLOWED_ORIGIN_PATTERNS` | `http://localhost:[*]` | Comma-separated origins allowed to call the API from a browser (customer web, admin) |
| `JWT_SECRET` | development-only value | HMAC key for access tokens, at least 32 bytes. **Must be set in production** |
| `CUSTOMER_TOKEN_TTL` | `30d` | Lifetime of customer tokens |
| `ADMIN_TOKEN_TTL` | `12h` | Lifetime of admin tokens |
| `ADMIN_EMAIL` | empty | Email of the first admin, created at startup if missing |
| `ADMIN_PASSWORD` | empty | Password of that admin (only used when it is created) |
| `GOOGLE_CLIENT_IDS` | empty | Google OAuth client ids accepted as ID token audience; empty disables Google sign-in ([setup](../../docs/google-sign-in.md)) |

## Endpoints

Errors use [problem details](https://www.rfc-editor.org/rfc/rfc9457) (`application/problem+json`) with a `code` property.

| Method and path | Auth | Description |
| --- | --- | --- |
| `POST /api/auth/signup` | Public | Create a customer account (`name`, `email`, `password` of 8 to 72 characters, optional `phone` with 10 to 13 digits in any format); returns `accessToken`, `expiresAt` and `account` |
| `POST /api/auth/login` | Public | Log in with `email` and `password`; same response |
| `POST /api/auth/google` | Public | Sign in or sign up with a Google `idToken`; same response. `503` when Google sign-in is not configured |
| `GET /api/auth/me` | Bearer token | The current account |
| `GET /api/customers/me` | Bearer token | The customer profile created at sign-up (`id`, `name`); 404 for a moment right after sign-up |
| `GET /api/admin/products` | Admin | Every product, active ones first, then by name |
| `GET /api/admin/products/{id}` | Admin | One product; `404 product-not-found` |
| `POST /api/admin/products` | Admin | Create a product (`name`, `price` in cents, `stampValue` and optional `rewardCost` in whole stamps, sent in hundredths (`100` = 1 stamp), `active`, `color` (`PINK`, `BLUE`, `BROWN`, `YELLOW`, `GREEN`, `PURPLE`, `AQUA` or `LILAC`) and `productionCost`, the cost of one unit in cents); `201` with `Location`. `409 product-name-taken` when the name is in use, ignoring case |
| `PUT /api/admin/products/{id}` | Admin | Replace a product's fields, same body; products are deactivated, never deleted |
| `GET /api/cards/me` | Customer | Cards of every customer linked to the logged-in account (`id`, `number`, `issuedAt`, `stamps` and `redeemed` in hundredths, `stampCapacity` = 10), newest number first |
| `GET /api/rewards/me` | Customer | Stamps the account can spend (`available`, hundredths, across every linked customer) and the active rewards cheapest first (`productId`, `name`, `cost`, `missing` = 0 when affordable) |
| `GET /api/admin/cards` | Admin | Every card with its `stamps` and `redeemed` (hundredths), `stampCapacity` and owner (`id`, `name`, `accountId` or `null`, `email` or `null`, `phone` digits or `null`, `anonymous`), newest number first |
| `POST /api/admin/cards` | Admin | Issue a card with the next sequential `number`, to an existing `customerId` or to a new anonymous customer named `customerName` (exactly one), with an optional `customerPhone`; `201`. `404 customer-not-found` for an unknown id |
| `GET /api/admin/customers?query=` | Admin | Up to 20 customers whose name or account email contains `query` (ignoring case), whose phone contains its digits (4 or more) or who owns the card number in it (`42`, `#00042`), anonymous or with an account, in alphabetical order; blank finds nothing |
| `POST /api/admin/customers/{id}/link` | Admin | Link an anonymous customer to `accountId` (final); returns the owner with the account email. `404 customer-not-found` / `account-not-found`, `409 customer-already-linked` |
| `GET /api/admin/purchases?customerId=&payment=` | Admin | One customer's purchases, or the latest 50 of the store without `customerId`; newest first, cancelled included. `payment` keeps only active purchases: `UNCHECKED` lists every one still unchecked, however old (no limit), `PAID` the paid ones (latest 50 of the store, or all of the customer); `400` for another value. Each has `customer`, `purchasedOn`, `status`, `items` (copied `productName`, `unitPrice`, `stampValue`, `quantity`), `total` (cents) and `stamps` (hundredths), `paymentStatus` (`UNCHECKED` for every new purchase, `PAID` once an admin checks the money; purchases from before V14 are `PAID`) and `paidAt` (null while unchecked) |
| `GET /api/admin/purchases?page=&size=&day=&customerId=&payment=` | Admin | One page of purchases, newest first: `purchases` (as above), `page` (starts at 1), `size` (1–100, default 50) and `total`, how many match in every page. `page` is required and is what chooses this answer over the plain list. `day` (`2026-12-15`), `customerId` and `payment` (`UNCHECKED` or `PAID`, active purchases only) are optional and combine; `400` for an invalid value |
| `GET /api/admin/purchases/{id}` | Admin | One purchase; `404 purchase-not-found` |
| `POST /api/admin/purchases` | Admin | Register for `customerId` or a new anonymous customer (`newCustomerName`, optional `newCustomerPhone`, created in the same transaction), optional `purchasedOn` (default today in São Paulo, never future) and `items` (`productId`, `quantity` 1–999, each product once); credits the stamps, opens a new card when one fills and returns `purchase` and the customer's `cards` with their `stamps`; `201`. `400 product-unavailable` (with `productId`), `purchase-date-in-future` or `invalid-purchase`, `404 customer-not-found` |
| `PUT /api/admin/purchases/{id}` | Admin | Correct `items` and optional `purchasedOn`; products already in the purchase keep their copied price and stamp value. The ledger reverses the old stamps and credits the new ones; returns `purchase` and `cards`. `409 purchase-cancelled` or `negative-balance`, plus the errors of `POST` |
| `POST /api/admin/purchases/{id}/cancel` | Admin | Cancel a purchase: it stays in the history as `CANCELLED` and its stamps are reversed; returns `purchase` and `cards`. `409 purchase-cancelled` or `negative-balance` |
| `POST /api/admin/purchases/{id}/pay` | Admin | Check a purchase as paid in full; a paid purchase keeps its first `paidAt`. Stamps and reports do not change; returns the purchase. `409 purchase-cancelled`, `404 purchase-not-found` |
| `POST /api/admin/purchases/{id}/unpay` | Admin | Take the check back (marked paid by mistake): `UNCHECKED`, `paidAt` null; returns the purchase. `409 purchase-cancelled`, `404 purchase-not-found` |
| `GET /api/admin/insights/sales?month=&products=` | Admin | Sales of a month (`2026-12`; default the current one in São Paulo), without cancelled purchases or redemptions: `quantity` and `revenue` (cents), `products` (`productId`, current `name`, `quantity`, `revenue`; most units first), `days` with sales (`day`, `sales` per `productId`) and `previous`, the totals of the month before (`from`, `to`), cut at today's day number while the month is running. `products` (comma-separated ids, optional) counts only those products in `quantity`, `revenue`, `days` and `previous`; the `products` ranking keeps every product. `400` for a malformed id |
| `GET /api/admin/production?month=` | Admin | Production of a month (`2026-12`; default the current one in São Paulo): `quantity`, `cost` (cents) and `days` with production, newest first, each with `day`, `quantity`, `cost` and `entries` (`productId`, current `name`, `quantity`, copied `unitCost`, `cost`) by name |
| `GET /api/admin/production/insights?month=&products=` | Admin | Production compared with sales (`2026-12`; default the current month in São Paulo): `quantity`, `cost` and `batches` (days with production) of the month, `soldCost` (units sold × current `productionCost`), `rewards` (`quantity` redeemed and their `cost`, at the production cost copied when redeemed; apart from `soldCost`), `stock` at the end of the last day (made − sold − redeemed; `quantity`, `value` at current cost; negative when production is missing) and `days`, every day up to today, oldest first, each with `made` (`productId`, `quantity`, `cost`), its `rewards` and its end-of-day `stock`. `products` (comma-separated ids, optional) counts only those products in every number, the stock included; `400` for a malformed id |
| `PUT /api/admin/production/{day}` | Admin | Replace the production of `day` (never future, São Paulo time) with `entries` (`productId`, `quantity` 0–9999, each product once); `0` or a product left out removes it. Products already recorded that day keep their copied unit cost; new ones copy the current `productionCost`. Returns the day. `400 product-not-found` (with `productId`) or `production-date-in-future` |
| `GET /api/admin/redemptions?customerId=` | Admin | Redemptions made for one customer, or the latest 50 of the store; newest first, cancelled included. Each has `customer`, `productId`, copied `productName`, `cost` (hundredths), `productionCost` (cents, copied from the product when redeemed) and `status` |
| `GET /api/admin/redemptions/rewards?customerId=` | Admin | Same body as `GET /api/rewards/me` for the account of a linked customer. `404 customer-not-found`, `409 customer-not-linked` |
| `POST /api/admin/redemptions` | Admin | Redeem `productId` for `customerId` (linked to an account): the cost is paid from the account's customers, oldest card first; returns `redemption` and the account's `cards`; `201`. `400 reward-unavailable`, `404 customer-not-found`, `409 customer-not-linked` or `insufficient-stamps` (with `cost` and `available`) |
| `POST /api/admin/redemptions/{id}/cancel` | Admin | Cancel a redemption: it stays as `CANCELLED` and the stamps return; returns `redemption` and `cards`. `404 redemption-not-found`, `409 redemption-cancelled` |
| `GET /actuator/health` | Public | Health check |
| `GET /actuator/modulith` | Admin | Module structure |

Send the token as `Authorization: Bearer <accessToken>`.

## Commands

| Command | Description |
| --- | --- |
| `./gradlew build` | Compile and run all quality gates (requires Docker) |
| `./gradlew bootRun` | Run the API |
| `./gradlew bootTestRun` | Run the API with a Testcontainers PostgreSQL |

## Project layout

```
src/main/java/com/keepcard/
  ApiApplication.java   entry point
  identity/             module: users, roles, authentication
  catalog/              module: products, price, stamp value, reward cost, color, production cost
  card/                 module: customers, cards, purchases, stamp ledger, redemptions
  production/           module: units made per day and product, with their copied cost, and the stock
src/main/resources/
  application.yml
  db/migration/         Flyway migrations
```

Each module is a direct subpackage of `com.keepcard`. Types in the module's root package are its **public API**; subpackages (`domain`, `application`, `infra`, `presentation`) are internal. [`ModularityTests`](./src/test/java/com/keepcard/ModularityTests.java) fails the build if a module reaches into another module's internals.

## Quality gates

Rules every change to the API must meet. `./gradlew check` runs all of them.

| Gate | Tool | Rule |
| --- | --- | --- |
| Formatting | [Spotless](https://github.com/diffplug/spotless) with palantir-java-format (Java) and ktlint (`*.gradle.kts`) | No diff; fix with `./gradlew spotlessApply` |
| Bug patterns | [Error Prone](https://errorprone.info/) | Zero warnings (`-Werror`, with `-Xlint:all`) |
| Javadoc and style | [Checkstyle](https://checkstyle.org/) ([`config/checkstyle/checkstyle.xml`](./config/checkstyle/checkstyle.xml)) | Javadoc on packages, public types and public methods; zero issues |
| Module boundaries | Spring Modulith `ApplicationModules.verify()` | No module uses another module's internals |
| Tests | JUnit 5 + AssertJ | Unit tests without Docker; integration tests tagged `@Tag("integration")` |
| Coverage | JaCoCo | **≥ 80%** line coverage over `src/main` (unit + integration, `ApiApplication` excluded) |

### Commands

| Command | Description |
| --- | --- |
| `./gradlew lint` | Formatting check, Checkstyle and compilation with Error Prone |
| `./gradlew spotlessApply` | Format code |
| `./gradlew test` | Unit tests (no Docker) |
| `./gradlew integrationTest` | Integration tests (requires Docker) |
| `./gradlew jacocoTestReport` | Coverage report in `build/reports/jacoco/test/html` |
| `./gradlew check` | Everything above plus the coverage minimum |

### Test types

| Type | Scope | Needs Docker |
| --- | --- | --- |
| Unit | Domain rules and use cases with in-memory fakes; module structure (`ModularityTests`) | No |
| Integration | Spring context, HTTP endpoints and persistence against PostgreSQL via Testcontainers, tagged `@Tag("integration")` | Yes |

### CI

[`api.yml`](../../.github/workflows/api.yml) runs on every pull request and on pushes to `main`, only when `apps/api/` or the workflow changes:

| Job | Runs |
| --- | --- |
| `Lint` | `./gradlew lint` |
| `Tests and coverage` | Unit and integration tests, JaCoCo report and the coverage minimum; reports are uploaded as the `api-reports` artifact |
| `api-gate` | Always; passes when the jobs above passed or were skipped. This is the required check in `main` branch protection |
