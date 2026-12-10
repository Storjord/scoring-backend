# Archery competition scoring: backend

Scores a club's indoor archery competition. Two phones per target record the same arrows independently, and the backend compares them.

## Read first

- `docs/qualification-round-spec.md` before any change to behaviour. It holds the rules (R1 to R27). The work is tracked in GitHub Issues.
- `CONTEXT.md` before naming a class, endpoint, table or page. Use its terms exactly.

## Rules come from the spec

David competes in archery and owns the rules. When the spec is silent, or a rule is marked **Assumed** and your change depends on it, ask him. General archery knowledge is often wrong for this club. When he answers, update the spec in the same pull request.

## Seams, red, green, review, pull request

Each issue is one pull request or more, and leaves something that runs.

1. Before the first test of an issue, list the seams you will test: the public functions or endpoints the tests call. Agree them with David. Test only at those seams.
2. Write one failing test named after the rule, such as `R15 lower value in each arrow position counts`. Run it and see it go red for the expected reason. Tests under `src/test/kotlin/**/acceptance/` are David's: a hook blocks edits to them. Change one only when he asks and has unlocked them for that turn with `! New-Item .claude/acceptance-unlocked`. Never create that file yourself, by any tool.
3. Write the least code that turns it green.
4. Repeat until the issue's rules are covered, then run `./gradlew check`.
5. Run `/code-review` and `/security-review` on the branch and fix what they find, keeping the tests green.
6. Run `./gradlew pitest`. It needs every mutant killed. A surviving mutant means a missing test, or code that no test could tell apart from the mutant: add the test, or rewrite the code so that mutant isn't generated (for example `minOf(a, b)` instead of `if (a <= b) a else b`). Never exclude a mutant or lower the threshold without asking David.
7. Open a pull request. Aim for under 200 changed lines, tests and generated files not counted. Larger work becomes several pull requests, each one mergeable alone. Go over only when splitting would leave a pull request that makes no sense alone, and say why in the description. In the description, list the rule ids covered and the one place a reviewer should look hardest.

## Architecture

- Scoring rules live in the `rules/` module: plain Kotlin with no Spring, database or clock. They take values and return values.
- The Spring Boot application lives in `app/`, grouped by feature. See `docs/adr/0001-modules-and-feature-packages.md`.
- The backend decides every score. The phone page, in a separate frontend repo, shows state and queues entries while offline.

## Public repo

Invent all names in tests, seed data and screenshots. Real scores and club members stay in the database. Secrets come from environment variables.

## Agent skills

### Issue tracker

Issues live in GitHub Issues for Storjord/scoring-backend, managed with the `gh` CLI. See `docs/agents/issue-tracker.md`.

### Triage labels

The five default triage labels: `needs-triage`, `needs-info`, `ready-for-agent`, `ready-for-human` and `wontfix`. See `docs/agents/triage-labels.md`.

### Domain docs

Single-context: `CONTEXT.md` and `docs/adr/` at the repo root, plus the rules in `docs/qualification-round-spec.md`. See `docs/agents/domain.md`.
