# 2. PostgreSQL through Spring Data JPA, with a Flyway-owned schema

Date: 2026-12-10. Status: accepted. Issue: #22.

## Context

Competitions, targets, entries and scorecards must survive a restart. The app runs at one club, with few concurrent users.

## Decision

**PostgreSQL, through Spring Data JPA.** Repositories are Spring Data interfaces inside each feature package (ADR 0001). Entities take the `Entity` suffix and stay inside their feature.

**Flyway owns the schema.** Until the first deployment (#23), the whole schema is one file, `V1__schema.sql` in `app/src/main/resources/db/migration/`, edited in place: no database worth keeping exists yet, and one file is easier to read than a history. From the first deployment, that file is never edited again, and each change is a new `V<n>__<description>.sql` file. Squashed on 2026-12-18 (#27). Tables and columns are singular snake case, such as `competition`. Hibernate never changes the schema: `ddl-auto=validate` stops the app when an entity doesn't match it.

**`open-in-view=false`.** A request can't load data lazily after the service returns. The service loads what it needs and returns `rules` values or response data.

**UUID ids, assigned by the application.** An entity has its id before it is saved, and ids don't reveal how many rows exist.

**Connection settings from environment variables, with no defaults:** `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` and `SPRING_DATASOURCE_PASSWORD`, which Spring reads without placeholders. Without them the app refuses to start, so a deployment can't fall back to a password published in this repo. For local runs, Spring Boot's Docker Compose support (a `developmentOnly` dependency, left out of the jar) makes `bootRun` start `compose.yaml` (`postgres:18`) and connect to it. That local database has no password (`POSTGRES_HOST_AUTH_METHOD: trust`) and listens on localhost only, so the repo holds no database password. A deployed database must require password authentication (#23). Tests skip it and use Testcontainers.

**Tests run against real PostgreSQL** through Testcontainers, locally and in CI, not an in-memory database. They need Docker and fail at once without it, and the Stop hook then asks whether Docker is running.

**Pitest has no exclusions for entities.** Mutants in entity getters must be killed by tests at the agreed seams, such as a repository round trip. Revisit with data from #3: if entities produce mutants that only trivial tests could kill, ask David before excluding them.

## Consequences

- `./gradlew check` needs Docker running.
- Spring Data can't tell an entity with an assigned id is new, so `save()` merges: a select, then an insert or an update. Saving a new entity with an id that already exists overwrites the stored row without an error. Harmless while the server makes every id with `UUID.randomUUID()`. If an endpoint ever takes an id from a client, implement `Persistable` so a duplicate fails.
- Versions to revisit, including `postgres:18`, are tracked in #23.
