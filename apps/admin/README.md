# admin

keep-card back office for store staff, built with [Next.js](https://nextjs.org/) (App Router) and Tailwind CSS. See [ADR 0003](../../docs/adr/0003-frontends.md) and the [style guide](../../docs/design/style-guide.md).

## Stack

| What      | Choice                                                                                       |
| --------- | -------------------------------------------------------------------------------------------- |
| Framework | Next.js 16 (App Router, Cache Components), React 19                                          |
| Language  | TypeScript                                                                                   |
| Styling   | Tailwind CSS 4 with the style guide tokens in [`src/app/globals.css`](./src/app/globals.css) |
| Fonts     | Fraunces and Nunito via `next/font`                                                          |

## Requirements

- Node.js 22+ and npm (tested with Node.js 26)
- The API running for live data (see [apps/api](../api/README.md)); without it the panel shows "API offline"

## Running

From this folder (`apps/admin`):

```bash
npm install
npm run dev
```

Open http://localhost:3000.

## Configuration

Copy `.env.example` to `.env.local` to override defaults.

| Variable       | Default                 | Description                           |
| -------------- | ----------------------- | ------------------------------------- |
| `API_BASE_URL` | `http://localhost:8080` | API base URL, read on the server only |

The admin talks to the API from the server (Server Components and Server Actions), so the API URL is never exposed to the browser.

## Authentication

- `/login` calls `POST /api/auth/login` from a Server Action and accepts only `ADMIN` accounts.
- The API token is kept in the httpOnly cookie `keepcard_admin_token`, which expires with the token.
- [`src/proxy.ts`](./src/proxy.ts) sends visitors without the cookie to `/login` (optimistic check); `requireAdmin` in [`src/lib/auth.ts`](./src/lib/auth.ts) validates the token with `GET /api/auth/me` on the server.
- The first admin is created by the API from `ADMIN_EMAIL` and `ADMIN_PASSWORD` (see [apps/api](../api/README.md#configuration)).

## Commands

| Command         | Description                |
| --------------- | -------------------------- |
| `npm run dev`   | Development server         |
| `npm run build` | Production build           |
| `npm start`     | Serve the production build |
| `npm run lint`  | ESLint                     |

## Project layout

```
src/app/          routes (App Router): (dashboard)/ for logged-in pages (`/` opens the purchases), login/, globals.css
src/proxy.ts      redirects visitors without a session to /login
src/components/   shared UI (sidebar, API status)
src/lib/          configuration and API clients
```

## Quality gates

Rules every change to the admin must meet. `npm run check` runs all but the E2E tests.

| Gate                   | Tool                                                                                        | Rule                                                                                    |
| ---------------------- | ------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------- |
| Lint                   | ESLint (`next/core-web-vitals`, `next/typescript`, plus `no-console` and type-only imports) | Zero issues                                                                             |
| Formatting             | Prettier with the Tailwind plugin (class sorting)                                           | No diff; fix with `npm run format`                                                      |
| Types                  | `tsc --noEmit` (strict)                                                                     | Zero errors                                                                             |
| Unit / component tests | Vitest + Testing Library (jsdom)                                                            | Files `src/**/*.test.ts(x)`                                                             |
| Coverage               | Vitest v8                                                                                   | **≥ 80%** lines, branches, functions and statements over `src/lib` and `src/components` |
| E2E                    | Playwright (Chromium)                                                                       | Specs in `e2e/`, against a production build                                             |

### Commands

| Command                                   | Description                                                    |
| ----------------------------------------- | -------------------------------------------------------------- |
| `npm run lint`                            | ESLint                                                         |
| `npm run format` / `npm run format:check` | Format / check formatting                                      |
| `npm run typecheck`                       | TypeScript                                                     |
| `npm test`                                | Unit and component tests                                       |
| `npm run test:coverage`                   | Tests with the coverage minimum                                |
| `npm run test:e2e`                        | Playwright E2E (first time: `npx playwright install chromium`) |
| `npm run check`                           | Lint, format, types and coverage                               |

E2E tests build the app and start it on port 3100 together with a small mock API ([`e2e/mock-api.mjs`](./e2e/mock-api.mjs)) that knows an admin (`admin@store.test` / `admin-secret`) and a customer. To test against the real API instead, start it with `ADMIN_EMAIL` and `ADMIN_PASSWORD` and set `E2E_API_BASE_URL=http://localhost:8080`, `E2E_ADMIN_EMAIL` and `E2E_ADMIN_PASSWORD`.

### CI

[`admin.yml`](../../.github/workflows/admin.yml) runs on every pull request and on pushes to `main`, only when `apps/admin/` or the workflow changes:

| Job                    | Runs                                                                     |
| ---------------------- | ------------------------------------------------------------------------ |
| Lint, format and types | `npm run lint`, `npm run format:check`, `npm run typecheck`              |
| Tests and coverage     | `npm run test:coverage`                                                  |
| E2E                    | Playwright against a production build; the report is uploaded on failure |
| `admin-gate`           | Always; the required check in `main` branch protection                   |
