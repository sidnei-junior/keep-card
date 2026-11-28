# api

keep-card backend: a Spring Boot **modular monolith** built with [Spring Modulith](https://spring.io/projects/spring-modulith). See [docs/architecture](../../docs/architecture/README.md) and [ADR 0002](../../docs/adr/0002-modular-monolith.md).

## Stack

| What | Choice |
| --- | --- |
| Language | Java 25 |
| Framework | Spring Boot 4.2, Spring Modulith 2.2 |
| Build | Gradle (Kotlin DSL) via the wrapper (`gradlew`) |
| Database | PostgreSQL 18, migrations with Flyway (`src/main/resources/db/migration`) |
| Tests | JUnit 5, Testcontainers |

## Requirements

- JDK 25 — Windows: `winget install EclipseAdoptium.Temurin.25.JDK`
- Docker Desktop running (local PostgreSQL and Testcontainers)

Gradle itself does not need to be installed; `./gradlew` downloads it.

## Running

From the repository root, start PostgreSQL:

```bash
docker compose up -d
```

Then, from this folder (`apps/api`):

```bash
./gradlew bootRun
```

Or, without docker compose, against a throwaway Testcontainers PostgreSQL:

```bash
./gradlew bootTestRun
```

Check it at http://localhost:8080/actuator/health. The module structure is at http://localhost:8080/actuator/modulith.

## Configuration

| Variable | Default | Description |
| --- | --- | --- |
| `DATABASE_URL` | `jdbc:postgresql://localhost:5432/keepcard` | JDBC URL |
| `DATABASE_USERNAME` | `keepcard` | Database user |
| `DATABASE_PASSWORD` | `keepcard` | Database password |

## Commands

| Command | Description |
| --- | --- |
| `./gradlew build` | Compile and run all tests (requires Docker) |
| `./gradlew test` | Run tests |
| `./gradlew bootRun` | Run the API |
| `./gradlew bootTestRun` | Run the API with a Testcontainers PostgreSQL |

## Project layout

```
src/main/java/com/keepcard/
  ApiApplication.java   entry point
  identity/             module: users, roles, authentication
  inventory/            module: products, stamp value, stock
  card/                 module: cards, purchases, stamp ledger, rewards, redemptions
src/main/resources/
  application.yml
  db/migration/         Flyway migrations
```

Each module is a direct subpackage of `com.keepcard`. Types in the module's root package are its **public API**; subpackages (`domain`, `application`, `infra`, `presentation`) are internal. [`ModularityTests`](./src/test/java/com/keepcard/ModularityTests.java) fails the build if a module reaches into another module's internals.
