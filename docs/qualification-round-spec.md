# Qualification round spec

Version one of a scoring system for a club's indoor archery competition. One organizer, 20 to 60 archers, two phones per target.

Terms are defined in `CONTEXT.md`. Rules have ids, such as R4, for use in tests and issues. Rules marked **Assumed** await confirmation from David.

## Scope

In: set up a competition, enter scores on two phones, settle disagreements, sign, show a ranking.

Later, in this order: recurve finals, compound finals, live leaderboard, MCP server.

Out: team events, age classes, other bow types, paper scorecards, archer accounts.

## Round and arrows

- **R1** A round is 60 arrows at 18 m, shot in 20 ends of 3. The maximum is 600. A scorecard refuses a 21st end.
- **R2** An arrow value is a whole number from 0 to 10. A miss is 0 and is shown as M.
- **R3** An entry has exactly 3 arrows, stored from highest to lowest. The order typed does not matter.
- **R4** Recurve and compound use the same calculation. Archers apply compound's inner 10 rule when they read the target, so the backend never adjusts a value.

## Access

- **R5** Each target has a QR code holding a link, with a short code printed below it. Opening the link gives a phone one of the target's two slots. No account is needed.
- **R6** A third phone is refused. The organizer can remove a phone, which frees its slot.
- **R7** The organizer and the judges log in.
- **R8 Assumed** A replacement phone gets the removed phone's uploaded entries. Ends that were never uploaded are typed in again. Uploads from a removed phone are refused.

## Score entry

- **R9** Each phone enters the arrows of every archer on the target, independently of the other phone.
- **R10** A target starts the next end only when the current end is settled for every archer on it. Other targets are unaffected.
- **R11** Uploading the same entry twice has the same effect as uploading it once.
- **R12** Entries are never changed or deleted. A correction is a new record.

## Comparing the two entries

| Situation | Result |
|---|---|
| **R13** Entries match | The end is settled with that score |
| **R14** Entries differ, neither is offline confirmed | Dispute. The target stops, the arrows stay in, and a judge enters the score |
| **R15** Entries differ, at least one is offline confirmed | The end is settled with the lower value in each arrow position |

- **R16** When a phone cannot reach the server, the archers compare the two screens. If they match, they confirm on both phones and continue. Both entries become offline confirmed and upload later. If the screens differ, the archers call a judge and type the judge's score on both phones.
- **R17** The log keeps both entries of every mismatch and the final score. For a dispute it also keeps which judge decided and when.
- **R18 Assumed** A judge can correct a settled end until the scorecard is signed. The log keeps the old score.

### Worked examples

| Phone A | Phone B | Offline confirmed | Expected |
|---|---|---|---|
| 10, 9, 8 | 8, 10, 9 | no | Settled: 10, 9, 8 |
| 10, 9, 8 | 10, 9, 9 | no | Dispute |
| 10, 9, 8 | 9, 9, 9 | yes | Settled: 9, 9, 8, total 26 |
| 10, 10, 8 | 10, 9, 9 | yes | Settled: 10, 9, 8, total 27 |
| 10, 9, M | 10, 8, 7 | yes | Settled: 10, 8, M, total 18 |
| 10, 9 | any | any | Entry refused: 2 arrows |
| 11, 9, 8 | any | any | Entry refused: 11 is not a value |

In the second example, the judge enters 10, 9, 8. The end is settled with that score and the target can continue.

## Signing

- **R19** A scorecard can be signed when all 20 ends are settled and both phones have uploaded everything.
- **R20 Assumed** The archer and one scorer on the same target sign, on either phone.
- **R21** A signed scorecard is final.

## Ranking

- **R22** Recurve and compound have separate rankings, ordered by total score.
- **R23** Ties are broken by most 10s, then most 9s. Archers still tied share the place, listed by name, and the next archer skips the shared places: 1, 1, 3. Within the cut, they share it only until the shoot-off in R26.
- **R24** The ranking counts settled ends during the round, and marks each archer as unsigned until their scorecard is signed.

### Worked example

| Archer | Total | 10s | 9s | Place |
|---|---|---|---|---|
| Archer C | 550 | 23 | 24 | 1 |
| Archer B | 550 | 22 | 27 | 2 |
| Archer A | 550 | 22 | 26 | 3 |

### Shoot-off

- **R26** Archers who still share a place within the cut each shoot one arrow. The higher value takes the better place. If the values are the same, a judge decides which arrow is closer to the center.
- **R27** The organizer sets the cut for each bow type as a number of places when setting up the competition, such as the places that go on to the finals. Bow types can have different cuts, since they can have different numbers of archers.

## Setup

- **R25 Assumed** The organizer registers archers by name and bow type, and places up to 4 on each target. A target needs at least 2 people to score, so an archer alone is scored by someone else.

## Technology

Kotlin, Spring Boot and PostgreSQL. React and TypeScript for the pages. Two public GitHub repos: this one for the backend, and a separate one for the pages. This spec covers both. The scoring page keeps working offline, so any shared environment needs HTTPS.

## Issues

Each issue is one pull request or more, and leaves something that runs.

0. **Upgrade Java.** Change the Gradle toolchain from Java 17 to 21. Done when the test suite passes on 21.
1. **Scoring rules.** Plain Kotlin, no database or web. Done when R1 to R4, R13 to R15, R22 and R23 pass, with every worked example as a test.
2. **Set up a competition.** The organizer logs in, registers archers, places them on targets and prints codes. R7, R25 and the codes from R5.
3. **Join a target.** Two browser profiles join, the third is refused. The rest of R5, and R6.
4. **Enter scores online.** Both phones enter a full round with matching scores. R9 to R13.
5. **Settle a dispute.** R14, R17 and R18.
6. **Score offline.** A phone loses its connection for three ends, then uploads. R8, R15 and R16.
7. **Sign and rank.** R19 to R24.
8. **Simulated competition.** A script plays 60 archers with mismatches and offline phones, and checks the final ranking against scores it generated.

Then test at the club: one target, two phones, paper alongside.
