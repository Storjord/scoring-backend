# Scoring backend

Scores a club's indoor archery competition. Two phones per target record the same arrows independently, and the backend compares them. The rules are in [docs/qualification-round-spec.md](docs/qualification-round-spec.md), and the terms in [CONTEXT.md](CONTEXT.md).

## Getting started

You need JDK 21 and Docker. Gradle comes with the wrapper.

1. Start Docker. The tests start their own PostgreSQL with Testcontainers, and fail straight away if Docker isn't running.
2. Run the tests and static checks:

   ```sh
   ./gradlew check
   ```

3. To run the application:

   ```sh
   ./gradlew :app:bootRun
   ```

   It starts the local database from `compose.yaml` and connects to it. Stop the database with `docker compose down`. Anywhere else, set `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` and `SPRING_DATASOURCE_PASSWORD`; without them the app refuses to start.

4. Before a pull request, run mutation testing. It needs every mutant killed:

   ```sh
   ./gradlew pitest
   ```

## Layout

- `rules/`: the scoring rules, plain Kotlin with no Spring, database or clock.
- `app/`: the Spring Boot application, grouped by feature. Flyway migrations are in `app/src/main/resources/db/migration/`.
- `docs/adr/`: the decisions behind the layout and the build.

`CLAUDE.md` describes how work is done in this repo, test first and one pull request at a time.
