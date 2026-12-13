# ADR 0005 — Product catalog without stock control

- **Status:** Accepted; fractional stamps superseded by [ADR 0006](./0006-whole-stamps.md)
- **Date:** 2026-11-29

## Context

The first store using keep-card sells dindins and does not want to track stock in the system: it only needs stamps. The original plan had an `inventory` module that decreased stock on purchases and redemptions through events, plus a separate rewards catalog pointing to inventory products.

The store also wants recurrence views in the admin later (returning customers, purchase frequency, best sellers, revenue), which need prices.

## Decision

- The `inventory` module becomes **`catalog`**: products with `name`, `price` (cents), `stampValue` (hundredths of a stamp), `active` and an optional `rewardCost` (hundredths of a stamp). **No stock.**
- A product with `rewardCost` **is a reward**; there is no separate rewards catalog. Each product has its own cost.
- Purchases record items (product + quantity) and copy the product's `price` and `stampValue` into each item.
- **Redemptions are made by an admin** in the admin app. The customer app only shows the rewards the customer can afford.
- No stock events: `PurchaseRegistered`, `PurchaseUpdated` and `RewardRedeemed` no longer have an `inventory` listener.

## Consequences

- **Positive:** fewer screens, fewer events and no eventual consistency between purchases and stock; purchase edits only touch the stamp ledger; price history is ready for reports.
- **Negative:** no stock alerts; if the store needs stock later, it comes back as a new module listening to purchase events.
- Milestones: *Inventory Management* becomes *Product Catalog* (including reward costs), *Rewards Catalog* is folded into it, and *Admin Insights* is added for recurrence views.
