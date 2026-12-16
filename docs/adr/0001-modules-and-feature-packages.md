# 1. Two Gradle modules, and feature packages in the application

Date: 2026-12-10. Status: accepted. Issue: #22.

## Context

The scoring rules must stay plain Kotlin: no Spring, database or clock. With one Gradle module, only review keeps a Spring or JPA import out of them. Storage (#22) and the endpoints (#3 onward) are about to add many Spring classes beside them.

## Decision

**Two sibling modules.** `rules/` holds the scoring rules and their tests, and depends only on the Kotlin standard library and ICU4J. ICU4J was added in #32 so that names sort with the same rules as PostgreSQL. `app/` is the Spring Boot application and depends on `rules`. The compiler now refuses a Spring import in `rules`. Shared build settings (Java version, detekt, Kover at 80% lines, pitest at 100%) live in the root `build.gradle.kts` and apply to both modules.

**Feature packages in `app/`.** Code is grouped by feature, such as `competition`, `target` and `scoring`, under `no.storjord.scoring`. Each feature holds its own layers: the REST endpoint, the service and the repository with its entities. The service converts between entities and `rules` values, so entities stay inside their feature and never reach `rules`.

**No port interfaces** between service and repository unless a feature needs one. Spring Data repositories are already interfaces, and the database tests will run against real PostgreSQL.

**Entities take an `Entity` suffix**, such as `CompetitionEntity`, so they don't clash with the `rules` value of the same name.

## Consequences

- A new rule goes in `rules/` and is tested there without starting Spring.
- Acceptance tests live in `rules/src/test/kotlin/no/storjord/scoring/acceptance/`. The edit hook matches any `src/test/kotlin/**/acceptance/` path, so it still blocks them.
- Each module has its own Kover and pitest report under `<module>/build/reports/`.
- `app/` pins detekt's Kotlin version, because only Spring's dependency management overrides it.
