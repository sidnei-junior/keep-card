# ADR 0003 — Frontends: Next.js admin and Flutter customer app

- **Status:** Accepted
- **Date:** 2026-11-28

## Context

keep-card has two kinds of users:

- **Store staff (admin):** manage products, stock, cards, purchases and rewards. Desktop browser, data-heavy screens (tables, forms).
- **Customers:** sign up, check their stamps and redeem rewards. Mostly on the phone, but a web version is useful too.

## Options considered

| Criteria | Next.js + React | Flutter | React Native + Expo |
| --- | --- | --- | --- |
| Web | First class (SSR, routing) | Supported (canvas rendering, weaker SEO, heavier first load) | Via React Native Web |
| Mobile | Browser only | Native Android and iOS from one codebase | Native Android and iOS |
| Admin tables and forms | Huge ecosystem | Possible, less common | Possible |
| Language | TypeScript | Dart | TypeScript |

## Decision

- **admin:** Next.js + React (TypeScript), in `apps/admin`.
- **customer:** Flutter, targeting Android and web (iOS later), in `apps/customer`.

## Consequences

- **Positive:** the admin gets the best web tooling for back-office screens; customers get a native mobile app and a web version from one codebase.
- **Negative:** two frontend stacks (TypeScript and Dart) to maintain; Flutter web is not indexed well by search engines, which is fine for a logged-in area.
- **Follow-up:** the visual style is defined in an interactive session before the first frontend is created.
