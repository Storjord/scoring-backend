# Archery competition scoring: backend

Scores a club's indoor archery competition. Two phones per target record the same arrows independently, and the backend compares them.

## Read first

- `docs/qualification-round-spec.md` before any change to behaviour. It holds the rules (R1 to R25) and the issues.
- `CONTEXT.md` before naming a class, endpoint, table or page. Use its terms exactly.

## Rules come from the spec

David competes in archery and owns the rules. When the spec is silent, or a rule is marked **Assumed** and your change depends on it, ask him. General archery knowledge is often wrong for this club. When he answers, update the spec in the same pull request.

## Red, green, pull request

1. Write one failing test named after the rule, such as `R15 lower value in each arrow position counts`. Run it and see it go red for the expected reason.
2. Write the least code that turns it green.
3. Repeat until the issue's rules are covered, then run the whole test suite.
4. Open a pull request of at most 200 changed lines, tests and generated files not counted. Larger work becomes several pull requests, each one mergeable alone. In the description, list the rule ids covered and the one place a reviewer should look hardest.

## Architecture

- Scoring rules are plain Kotlin with no Spring, database or clock. They take values and return values.
- The backend decides every score. The phone page, in a separate frontend repo, shows state and queues entries while offline.

## Public repo

Invent all names in tests, seed data and screenshots. Real scores and club members stay in the database. Secrets come from environment variables.
