# ADR 0006 — Whole stamps only

- **Status:** Accepted
- **Date:** 2026-12-12

## Context

Products could earn fractions of a stamp. In practice every dindin earned 0.5 stamp and every reward cost 10 stamps, so the fraction did not tell products apart: it only hid the real rule, one reward every 20 dindins. "Half a stamp" is also harder to explain to customers than "one dindin, one stamp".

## Decision

- Products earn and cost **whole stamps**. The API, the admin form and a database constraint reject fractions.
- 1 dindin = **1 stamp** and a reward costs **20 stamps**, two full cards. Customers are exactly as close to a reward as before.
- Migration `V10` doubles products, purchase items, stamp entries and redemptions. The history is doubled too because editing or cancelling an old purchase reverses the stamps it earned. Customers whose doubled stamps fill their last card get the next one.
- The API **keeps using hundredths** (`100` = 1 stamp). The API, the admin and the customer app are deployed at different times, and changing the unit would show balances 100 times off in between.

## Consequences

- **Positive:** a rule anyone can repeat, and stamps are drawn either full or empty.
- **Negative:** a product worth less than the others needs the others to be worth more (mini = 1, regular = 2) and reward costs to follow.
- **Negative:** the hundredths are now just a unit nobody needs; removing them is a separate, coordinated change.
