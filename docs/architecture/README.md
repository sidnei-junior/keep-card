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
    inventory
    card
  end
  card -- public API --> inventory
  card -- public API --> identity
  card -. events .-> inventory
  api --> db[(PostgreSQL)]
```

**Legend:** solid line = synchronous call · dashed line = internal event

> The previous event-driven drawing ([`base.png`](./base.png), source [`base.excalidraw`](./base.excalidraw)) describes the paused microservices design and will be redrawn for the modular monolith.

## Apps

| App | Path | Stack | Users |
| --- | --- | --- | --- |
| `api` | `apps/api` | Java, Spring Boot, Spring Modulith, PostgreSQL | — |
| `admin` | `apps/admin` | Next.js + React | Store staff: products, stock, cards, purchases, rewards |
| `customer` | `apps/customer` | Flutter (mobile + web) | Customers: sign up, check stamps, redeem rewards |

`services/notification-service` (Go) is **paused**; see [ADR 0001](../adr/0001-notification-service-language.md).

## Modules

Each module is a top-level package of the API. Other modules may only use its **public API** (the types in the module's root package); everything in subpackages is internal.

### identity

Users and authentication.

- Sign-up and login for customers; admin accounts for store staff.
- Roles: `CUSTOMER`, `ADMIN`.

### inventory

Product catalog and stock.

- Product fields include `stampValue`: how much of a stamp one unit is worth, in **hundredths of a stamp** (`100` = 1 stamp, `70` = 0.7 stamp).
- Stock decreases when a purchase is registered or a reward is redeemed, and is adjusted when a purchase is edited.

### card

The core domain: cards, purchases, the stamp ledger, rewards and redemptions. They live in one module so the stamp balance can be checked and updated in a single transaction.

- **Cards** have a unique `number` and are created **without an owner** by an admin. An admin later links an ownerless card to an existing user (one user, many cards).
- **Purchases** are registered on a card. Each one credits `sum(stampValue × quantity)` stamps. Purchases are **editable** (e.g. a product was exchanged).
- **Stamp ledger:** every change is an entry linked to its card — credit (purchase), reversal (purchase edit) or debit (redemption). Entries are never overwritten.
- **Balance** belongs to the **user**: the sum of the ledger entries of all their cards.
- **Rewards** point to an inventory product and have a stamp cost.
- **Redemptions** are only allowed for users with linked cards and enough balance.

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
| **Direct call** through the other module's public API | The caller needs an answer | `card` reads a product's `stampValue` from `inventory` |
| **Internal event** (Spring application events) | Side effects in another module | `card` publishes `PurchaseRegistered`; `inventory` decreases stock |

Events are published inside the transaction and stored by Spring Modulith's **event publication registry** (outbox), so a listener failure does not lose the event.

| Event | Publisher | Listener | Effect |
| --- | --- | --- | --- |
| `PurchaseRegistered` | `card` | `inventory` | Decrease stock |
| `PurchaseUpdated` | `card` | `inventory` | Adjust stock by the difference |
| `RewardRedeemed` | `card` | `inventory` | Decrease stock of the reward product |

**Event naming convention:** `<Entity><PastTenseVerb>`, e.g. `PurchaseRegistered`.

Module boundaries are verified by a test with `ApplicationModules.verify()`: accessing another module's internals breaks the build.

## Key decisions

| Decision | Reason |
| --- | --- |
| Modular monolith instead of microservices | One process and one deploy, cheap to host; modules can still be extracted later. See [ADR 0002](../adr/0002-modular-monolith.md). |
| One PostgreSQL database, tables owned by modules | Simple operations; a module never queries another module's tables. |
| Stamps as integers in hundredths | Avoids floating point errors, like money in cents. |
| Ledger instead of a balance column | Purchase edits and redemptions stay auditable. |
| Block purchase edits that would make the balance negative | Rewards already redeemed cannot be taken back. |
| Balance per user, not per card | Linking a card adds its stamps to what the user already has. |
