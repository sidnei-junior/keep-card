# admin

keep-card back office for store staff, built with [Next.js](https://nextjs.org/) (App Router) and Tailwind CSS. See [ADR 0003](../../docs/adr/0003-frontends.md) and the [style guide](../../docs/design/style-guide.md).

## Stack

| What | Choice |
| --- | --- |
| Framework | Next.js 16 (App Router, Cache Components), React 19 |
| Language | TypeScript |
| Styling | Tailwind CSS 4 with the style guide tokens in [`src/app/globals.css`](./src/app/globals.css) |
| Fonts | Fraunces and Nunito via `next/font` |

## Requirements

- Node.js 22+ and npm (tested with Node.js 26)
- The API running for live data (see [apps/api](../api/README.md)); without it the dashboard shows "API offline"

## Running

From this folder (`apps/admin`):

```bash
npm install
npm run dev
```

Open http://localhost:3000.

## Configuration

Copy `.env.example` to `.env.local` to override defaults.

| Variable | Default | Description |
| --- | --- | --- |
| `API_BASE_URL` | `http://localhost:8080` | API base URL, read on the server only |

The admin talks to the API from the server (Server Components and Server Actions), so the API URL is never exposed to the browser.

## Commands

| Command | Description |
| --- | --- |
| `npm run dev` | Development server |
| `npm run build` | Production build |
| `npm start` | Serve the production build |
| `npm run lint` | ESLint |

## Project layout

```
src/app/          routes (App Router): layout.tsx, page.tsx, globals.css
src/components/   shared UI (sidebar, API status)
src/lib/          configuration and API clients
```
