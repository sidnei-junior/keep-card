# AGENTS.md

Guidelines for AI coding agents working on keep-card. Human contributors follow the same rules — see [CONTRIBUTING.md](./CONTRIBUTING.md) for the full workflow.

## Project

Monorepo for a loyalty card platform built as a **modular monolith**: a Spring Boot + Spring Modulith API (`apps/api`), a Next.js admin (`apps/admin`) and a Flutter customer app (`apps/customer`). API modules talk through public APIs and internal events, never through each other's internals or tables. Architecture: [docs/architecture](./docs/architecture/README.md). Decisions: [docs/adr](./docs/adr/). Local infrastructure: [docs/local-setup.md](./docs/local-setup.md). Production: [docs/production.md](./docs/production.md).

`services/notification-service` (Go) is **paused**; do not extend it unless asked.

## Code comments

### Go

Go code must contain **only doc comments** (godoc):

- Comment the `package` and exported identifiers (types, functions, methods, constants, variables).
- Start each doc comment with the identifier name, e.g. `// Load reads the configuration...`.
- Doc comments may explain *why* a design decision was made (e.g. manual ack after processing).

Do **not** write:

- Inline comments inside function bodies.
- Tutorial-style comments explaining language features.
- Comments that restate what the code does.

Clear names are the documentation: prefer named constants and well-named variables over a comment, e.g. `ch.Consume(queue, consumerTag, autoAck, exclusive, noLocal, noWait, nil)` instead of `false, // autoAck`.

### Java

The same rule applies to Java: **only Javadoc** on packages (`package-info.java`), public types and public methods. No inline comments inside method bodies and no comments that restate the code.

### TypeScript

Same spirit: no inline or tutorial comments. Use a TSDoc comment only when an exported function or component needs to explain *why*; names and types should say *what*.

## Go testing

- Use the standard library only (`testing`); no assertion libraries such as testify.
- Write table-driven tests with `t.Run` subtests whenever there is more than one scenario.
- Use `t.Setenv`, `t.TempDir` and similar helpers so tests clean up after themselves.
- Keep business logic out of infrastructure code so it can be unit tested (e.g. an event handler interface separated from the RabbitMQ consumer).
- Tests that need real infrastructure (RabbitMQ via testcontainers-go) go in files tagged `//go:build integration`.
- Each service's quality gates (linters, coverage minimum) are listed in its README.

## Java testing

- JUnit 5 with AssertJ (both come with Spring Boot's test starter); no other assertion libraries.
- Use `@ParameterizedTest` when there is more than one scenario for the same behavior.
- Unit-test domain rules and use cases with in-memory fakes of the ports; no Spring context.
- Tests that need Spring and PostgreSQL (Testcontainers) are tagged `@Tag("integration")`.
- Keep `ModularityTests` passing: modules only use each other's public API.
- Quality gates (formatter, Error Prone, Checkstyle, coverage minimum) are listed in [apps/api/README.md](./apps/api/README.md#quality-gates).

## Admin (Next.js) testing

- `apps/admin` uses Next.js 16, which differs from older versions: read `apps/admin/node_modules/next/dist/docs/` before writing Next.js code (see [apps/admin/AGENTS.md](./apps/admin/AGENTS.md)).
- Vitest + Testing Library for units and components; `it.each` when there is more than one scenario; query by role and accessible name.
- Playwright E2E specs live in `apps/admin/e2e/`.
- UI copy is Brazilian Portuguese; code is English. Follow the [style guide](./docs/design/style-guide.md) tokens, never raw hex values in components.
- Quality gates are listed in [apps/admin/README.md](./apps/admin/README.md#quality-gates).

## Customer (Flutter) testing

- Import widgets from `package:material_ui/material_ui.dart` (Flutter 3.50+), not `package:flutter/material.dart`.
- Dart doc comments (`///`) on every public member (`public_member_api_docs`); no other comments.
- Unit and widget tests in `apps/customer/test/` mirror `lib/`; use a list of record cases and a `for` loop when there is more than one scenario.
- Inject I/O (e.g. `http.Client`, loader functions) so tests use `MockClient` or fakes, never the network.
- Integration tests live in `apps/customer/integration_test/` and run on Chrome with `flutter drive`.
- Colors and fonts come from `KeepCardColors` / `KeepCardFonts`, never raw values in widgets.
- Quality gates are listed in [apps/customer/README.md](./apps/customer/README.md#quality-gates).

## Conventions

- **Language:** code, commits, branch names and checklists in English; issue and PR descriptions in English and Brazilian Portuguese (EN + PT-BR).
- **Commits and PR titles:** [Conventional Commits](https://www.conventionalcommits.org/), imperative mood, optional free-form scope (usually the service name).
- **Branches:** `<type>/<short-description>`, without the issue number.
- **Merging:** `main` is protected; every change goes through a PR and is squash-merged.
- **Git hooks:** Lefthook runs lint, commit message checks and unit tests (see [CONTRIBUTING.md](./CONTRIBUTING.md#git-hooks)). Never bypass them with `--no-verify`; fix the reported problem instead.
- **Formatting:** follow [`.editorconfig`](./.editorconfig) (LF, UTF-8; tabs for Go, 4 spaces for Python, 2 spaces otherwise). Go code must be `gofmt`-clean.
- **Decisions:** record significant architecture or technology decisions as ADRs in `docs/adr/`.
