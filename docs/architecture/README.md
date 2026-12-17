# keep-card — Architecture

## Overview

keep-card is a loyalty card platform: customers collect stamps on purchases and redeem rewards once they have enough stamps.

The system is a **modular monolith**: a single Spring Boot API split into business modules with explicit boundaries, plus two frontends.

```mermaid
flowchart LR
  admin[admin<br/>Next.js + React] -- HTTP --> api
  customer[customer<br/>Flutter mobile + web] -- HTTP --> api
  subgraph api[api — Spring Boot + Spring Modulith]
    identity
    catalog
    card
    production
  end
  card -- public API --> catalog
  production -- public API --> catalog
  production -- public API --> card
  card -- public API --> identity
  identity -. events .-> card
  api --> db[(PostgreSQL)]
```

**Legend:** solid line = synchronous call · dashed line = internal event

> The previous event-driven drawing ([`base.png`](./base.png), source [`base.excalidraw`](./base.excalidraw)) describes the paused microservices design and will be redrawn for the modular monolith.

## Apps

| App | Path | Stack | Users |
| --- | --- | --- | --- |
| `api` | `apps/api` | Java, Spring Boot, Spring Modulith, PostgreSQL | — |
| `admin` | `apps/admin` | Next.js + React | Store staff: products, cards, purchases, redemptions |
| `customer` | `apps/customer` | Flutter (mobile + web) | Customers: sign up, check stamps, see the rewards they can get |

`services/notification-service` (Go) is **paused**; see [ADR 0001](../adr/0001-notification-service-language.md).

## Modules

Each module is a top-level package of the API. Other modules may only use its **public API** (the types in the module's root package); everything in subpackages is internal.

### identity

Accounts and authentication.

- An **Account** is a login: email, password hash (or a Google identity) and a role, `CUSTOMER` or `ADMIN`.
- Sign-up with name, email and password, or with Google; login returns a **JWT** signed by the API.
- The first admin account is created from environment variables when the API starts.
- Publishes `AccountRegistered` (account id, name, email) when a customer account is created.

### catalog

The products the store sells. There is **no stock control**: the store only registers products and, on each purchase, how many units were bought. See [ADR 0005](../adr/0005-catalog-without-stock.md).

- A **Product** has a `name`, a `price` in **cents** (`650` = R$ 6.50), a `stampValue` and an `active` flag; inactive products cannot be added to new purchases.
- `stampValue` is how many **whole stamps** one unit earns, stored in hundredths (`100` = 1 stamp). Fractions are rejected, see [ADR 0006](../adr/0006-whole-stamps.md).
- `rewardCost` is optional: when set, the product **is a reward** and costs that many stamps (in hundredths too); when empty, it cannot be redeemed. Each product has its own cost.
- `color` is one of eight label colors the admin charts use, and `productionCost` is what one unit costs to make, in cents.

### card

The core domain: customers, cards, purchases, the stamp ledger and redemptions. They live in one module so the stamp balance can be checked and updated in a single transaction.

- **Customers** are the people the store knows, with a `name`, an optional `phone` (digits only, given at sign-up or by the admin) and an optional `accountId`. Admins find them by name, account email or part of the phone:
  - A customer **with an account** is created when `AccountRegistered` arrives.
  - An **anonymous customer** (no account) is created by an admin when issuing a card: a card always needs at least a customer name.
  - **Linking:** an admin links an anonymous customer to an existing account; the customer keeps its history and records `accountId` and `linkedAt`. Links are **final** (no unlinking). An account can therefore have several customers (its own plus any linked anonymous ones).
- **Cards** exist only in the system (no physical card). They have a unique sequential `number`, shown as `#00001`, and belong to a customer (one customer, many cards). The customer app lists every card of the account's customers.
- A card holds **10 stamps**. When a purchase fills a card, the system opens a new card for the same customer and the overflow goes to it (9 + 3 fills the card and starts the next one with 2).
- Each card records how many stamps were **redeemed** from it. The apps always draw 10 slots per card, marking earned and redeemed stamps.
- **Purchases** are registered by an admin on a card, with items (product + quantity). Each one credits `sum(stampValue × quantity)` stamps. Items keep a **copy** of the product price and `stampValue` at purchase time, so later catalog changes do not rewrite history or reports. Purchases are **editable** (e.g. a product was exchanged).
- **Stamp ledger:** every change is an entry linked to its card — credit (purchase), reversal (purchase edit) or debit (redemption). Entries are never overwritten.
- **Balance** belongs to the **account**: the sum of the ledger entries of all cards of all customers linked to it. An anonymous customer's balance is the sum of its own cards.
- **Rewards** are the catalog products with a `rewardCost`. The customer app lists the ones the customer can afford.
- **Redemptions** are made by an **admin** in the admin app (the customer shows the app at the counter); they are only allowed for customers linked to an account and with enough balance, and debit `rewardCost` from the ledger. A redemption may use **part** of a card's stamps (e.g. 7 of 10); the order in which cards are used is decided with Reward Redemption.

```mermaid
erDiagram
  ACCOUNT ||--o{ CUSTOMER : "linked to (optional)"
  CUSTOMER ||--o{ CARD : owns
  CARD ||--o{ STAMP_ENTRY : "ledger"
```

`ACCOUNT` lives in `identity`; `CUSTOMER`, `CARD` and `STAMP_ENTRY` live in `card`, which stores only the account id.

### production

What the store makes each day, recorded by the admin.

- A **production entry** is the units of one product made on a day (at most one per product and day). It keeps a **copy** of the product's `productionCost`, like purchases copy the price, so a later cost change does not rewrite past days.
- The admin saves a **whole day** at once; editing a day keeps the costs copied before and copies the current cost only for products new to that day.
- Days are counted in the store's time zone (São Paulo) and cannot be in the future.
- **Stock** is everything ever made minus everything ever sold, read from `card`'s `SalesLedger`. It is not stored, and it may go **negative**: that tells the admin some production is missing from the log. Stock and the cost of the units sold are valued at each product's **current** `productionCost`.

## Layers

Every module follows the same layers:

| Layer | Responsibility |
| --- | --- |
| `domain` | Entities and pure business rules, no framework dependencies |
| `application` | Use cases and the **ports** (interfaces) they need |
| `infra` | Port implementations: persistence, adapters to other modules |
| `presentation` | HTTP controllers, request validation, status codes |

Use cases receive their dependencies through the constructor, typed by the ports, so unit tests use in-memory fakes and implementations can be swapped without touching use cases.

## Module communication

| Style | When | Example |
| --- | --- | --- |
| **Direct call** through the other module's public API | The caller needs an answer | `card` reads a product's price, `stampValue` and `rewardCost` from `catalog`; `production` reads units sold per day from `card` |
| **Internal event** (Spring application events) | Side effects in another module | `identity` publishes `AccountRegistered`; `card` creates the customer |

Events are published inside the transaction and stored by Spring Modulith's **event publication registry** (outbox), so a listener failure does not lose the event.

| Event | Publisher | Listener | Effect |
| --- | --- | --- | --- |
| `AccountRegistered` | `identity` | `card` | Create the account's customer |

**Event naming convention:** `<Entity><PastTenseVerb>`, e.g. `PurchaseRegistered`.

Module boundaries are verified by a test with `ApplicationModules.verify()`: accessing another module's internals breaks the build.

## Key decisions

| Decision | Reason |
| --- | --- |
| Modular monolith instead of microservices | One process and one deploy, cheap to host; modules can still be extracted later. See [ADR 0002](../adr/0002-modular-monolith.md). |
| One PostgreSQL database, tables owned by modules | Simple operations; a module never queries another module's tables. |
| Whole stamps only, stored in hundredths | One dindin, one stamp is easy to explain; the unit stayed so the apps can be deployed separately. See [ADR 0006](../adr/0006-whole-stamps.md). |
| Ledger instead of a balance column | Purchase edits and redemptions stay auditable. |
| Block purchase edits that would make the balance negative | Rewards already redeemed cannot be taken back. |
| Balance per account, not per card | Linking an anonymous customer adds its stamps to what the account already has. |
| Account (identity) separate from Customer (card) | Customers can collect stamps before creating an account; identity stays focused on authentication. |
| No stock control | The store only needs stamps; products are registered and purchases record quantities. See [ADR 0005](../adr/0005-catalog-without-stock.md). |
| Price and `stampValue` copied into purchase items | History and future recurrence reports stay correct after catalog changes. |
| Redemption done by the admin | No "ghost" redemptions: stamps are only debited when the product is handed over. |
| JWT signed by the API | Same mechanism for the mobile app, the web app and the admin; Google sign-in exchanges a Google ID token for our JWT. |
