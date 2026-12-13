# Style guide

keep-card's visual identity is **warm and cozy** ("style A"): cream backgrounds, terracotta accents, a serif display face and a rounded sans for text. Both frontends (admin and customer) follow it. Light theme only for now.

Mocks: [style mocks canvas](https://claude.ai/artifact/UuJf2sGjHmKV1bYhJqhQ4F) (style A, first row). The first store sells *dindins* (ninho com geleia de morango, doce de leite, ninho com Nutella, maracujá, paçoca), which is why the stamp icon is a dindin.

## Colors

| Token | Hex | Use |
| --- | --- | --- |
| `cream` | `#F6EFE4` | Page background |
| `surface` | `#FFFBF5` | Cards, tables, panels |
| `line` | `#E8D9C4` | Borders and dividers |
| `ink` | `#3B2418` | Main text |
| `ink-muted` | `#6E5040` | Secondary text |
| `accent` | `#8A3E1E` | Primary buttons, links, the stamp card |
| `accent-strong` | `#5E2810` | Hover / pressed accent |
| `accent-soft` | `#F1DCC8` | Badges and chips on light surfaces |
| `on-accent` | `#FFF8EE` | Text and icons on `accent` |
| `sidebar` | `#4A2C1D` | Admin navigation background |
| `alert` | `#A3401A` | Errors and warnings |
| `success` | `#5B6E4A` | Success states |

Text must keep a 4.5:1 contrast ratio; `ink-muted` is the lightest color allowed for text on `cream` or `surface`.

### Flavours

Chart colors, one per flavour. The color follows the product's position in the catalog, oldest first, so a flavour keeps it in every month and filter.

| Token | Hex | Position |
| --- | --- | --- |
| `flavour-1` | `#E2588C` | 1st product |
| `flavour-2` | `#2F7FB8` | 2nd |
| `flavour-3` | `#8A3E1E` | 3rd |
| `flavour-4` | `#E0A010` | 4th |
| `flavour-5` | `#7650B8` | 5th |
| `flavour-6` | `#5F9A2E` | 6th |
| `flavour-other` | `#9A8A7C` | Every product after the 6th, grouped as "Outros sabores" |

The order was checked for color vision deficiencies. Charts always keep a legend, a 2 px gap between segments and a table with the same numbers, so color is never the only clue; text never uses these colors.

## Typography

| Role | Font | Weights |
| --- | --- | --- |
| Display (titles, balances) | [Fraunces](https://fonts.google.com/specimen/Fraunces) | 500, 700 |
| Text and UI | [Nunito](https://fonts.google.com/specimen/Nunito) | 400, 600, 700, 800 |

## Shape and spacing

- Radius: 18 px for cards and panels, 12 px for menu items, fully rounded (pill) for buttons and badges.
- Touch targets at least 44 px high.
- Icons: simple stroke icons (2 px), never emoji.

## Stamps

- One stamp = one circle on the card. Stamps are whole: a circle is either filled or empty, and fades once the stamp is spent on a reward.
- The UI shows whole numbers (`1 carimbo`, `7 carimbos`), while the API sends hundredths (`700`). See [ADR 0006](../adr/0006-whole-stamps.md).

## Implementation

| App | Where the tokens live |
| --- | --- |
| `admin` | Tailwind theme in [`apps/admin/src/app/globals.css`](../../apps/admin/src/app/globals.css); fonts via `next/font` |
| `customer` | [`apps/customer/lib/src/theme/`](../../apps/customer/lib/src/theme/): `KeepCardColors` and a Material 3 `ThemeData`; fonts bundled as assets |
