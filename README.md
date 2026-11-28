# keep-card

Monorepo for a loyalty card platform: customers collect stamps on purchases and redeem rewards.

## Architecture

A **modular monolith**: one Spring Boot API plus a Next.js admin and a Flutter customer app. See [docs/architecture](./docs/architecture/README.md) and the [ADRs](./docs/adr/).

## Repository layout

| Path | Description |
| --- | --- |
| [`apps/`](./apps/README.md) | `api`, `admin` and `customer` apps |
| `services/notification-service` | Go RabbitMQ consumer — **paused** |
| `docs/` | Architecture, ADRs and local setup |

## Getting started

- [Local setup](./docs/local-setup.md): Docker and PostgreSQL.
- [Contributing](./CONTRIBUTING.md): workflow, conventions and git hooks.
