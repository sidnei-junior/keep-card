# ADR 0002 — Modular monolith with Spring Boot and Spring Modulith

- **Status:** Accepted
- **Date:** 2026-11-28

## Context

keep-card started as event-driven microservices (identity, card, inventory, notification) communicating through RabbitMQ. Only `notification-service` was built, as a skeleton.

For a small team and a few users, microservices add cost without benefit: one deploy and one database per service, a broker to operate, eventual consistency between card and inventory, and harder end-to-end tests. The project targets free or cheap hosting.

## Options considered

| Criteria | Microservices + RabbitMQ | Modular monolith (Spring Modulith) | Plain monolith |
| --- | --- | --- | --- |
| Deploys | One per service | One | One |
| Infrastructure | Broker + N databases | One database | One database |
| Module boundaries | Enforced by the network | Enforced by `ApplicationModules.verify()` | By convention only |
| Communication | Async messages over the network | In-process calls and events with an outbox | In-process calls |
| Consistency | Eventual | Transactional within a module; reliable events between modules | Transactional |
| Extracting a module later | Already separate | Swap adapters; events can be externalized to a broker | Large refactor |

## Decision

Build the backend as a **modular monolith** with **Spring Boot** and **Spring Modulith**, in Java, using **Gradle (Kotlin DSL)**, **Java 25** and **PostgreSQL** with **Flyway** migrations.

- Modules: `identity`, `inventory`, `card` (see [architecture](../architecture/README.md)).
- Modules talk through direct calls to public APIs when they need an answer, and through internal events for side effects.
- Events use Spring Modulith's event publication registry, so they are not lost if a listener fails.
- RabbitMQ is not used between modules.

## Consequences

- **Positive:** one process to run, test and deploy; module boundaries checked in CI; transactional stamp balance; simple end-to-end tests with one database.
- **Negative:** a JVM app needs more memory than the Go service (roughly 300–500 MB), which limits the free hosting options; a GraalVM native image is a possible mitigation.
- **Follow-up:** the deploy target is decided after the first feature milestone. `services/notification-service` is paused; ADR 0001 stays for reference.
