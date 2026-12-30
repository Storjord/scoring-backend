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

- **R5** Each target has a QR code holding a link, with a short code printed below it. Opening the link gives a phone one of the target's two slots. No account is needed. The target code is 6 characters from `23456789ABCDEFGHJKMNPQRSTUVWXYZ`, random, and unique among targets of competitions that aren't finished. The organizer can make a new code for a target, which stops the old one working. A target that becomes hosted loses its code (R25), and gets a new one when it stops being hosted.
- **R6** A third phone is refused. The organizer can remove a phone, which frees its slot.
- **R7** Only accounts log in: Google accounts whose verified email is on the allowlist. Judges and scorers have no account. Removing an email from the allowlist refuses that account's next login.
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
| **R14** Entries differ, neither is offline confirmed | Dispute. The target stops, the arrows stay in, and a judge calls the arrows in person. The scorers type the call on both phones as new entries, and the end is settled when they match |
| **R15** Entries differ, at least one is offline confirmed | The end is settled with the lower value in each arrow position |

- **R16** When a phone cannot reach the server, the archers compare the two screens. If they match, they confirm on both phones and continue. Both entries become offline confirmed and upload later. If the screens differ, the archers call a judge and type the judge's call on both phones.
- **R17** The log keeps every entry of a mismatch, including the entries typed after a judge's call, and the final score. It does not record which judge called.
- **R18 Assumed** The organizer can correct a settled end until the scorecard is signed, for example when a judge asks. The log keeps the old score.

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

In the second example, the judge calls 10, 9, 8 and the scorers type it on both phones. The two new entries match, so the end is settled with that score and the target can continue.

## Signing

- **R19** A scorecard can be signed when all 20 ends are settled and both phones have uploaded everything.
- **R20 Assumed** The archer and one scorer on the same target sign, on either phone.
- **R21** A signed scorecard is final.

## Ranking

- **R22** Recurve and compound have separate rankings, ordered by total score.
- **R23** Ties are broken by most 10s, then most 9s. Archers still tied share the rank, listed by name and then membership number, in R28's order, and the next archer skips the shared ranks: 1, 1, 3. Within the cut, they share it only until the shoot-off in R26.
- **R24** The ranking counts settled ends during the round, and marks each archer as unsigned until their scorecard is signed.

### Worked example

| Archer | Total | 10s | 9s | Rank |
|---|---|---|---|---|
| Archer C | 550 | 23 | 24 | 1 |
| Archer B | 550 | 22 | 27 | 2 |
| Archer A | 550 | 22 | 26 | 3 |

### Shoot-off

- **R26** Archers who still share a rank within the cut each shoot one arrow. The higher value takes the better rank. If the values are the same, a judge decides which arrow is closer to the center. Both phones of the target where the shoot-off is shot enter the values, and the judge's call when needed. The result counts when the two phones agree.
- **R27** The organizer sets the cut for each bow type as a number of ranks when setting up the competition, such as the ranks that go on to the finals. Bow types can have different cuts, since they can have different numbers of archers.

## Setup

- **R25** The organizer registers archers by name, bow type and membership number, and places 1 to 4 on each target, one at each position A to D. An archer alone on a target is scored on the phones of a neighbouring target the organizer chooses, numbered one above or below. That host target then also waits for that archer's end (R10), and the single archer's target has no target code. A target hosts at most one other target, and a hosted target can't host. The host target lasts only while the hosted target has exactly one archer and the host has at least one: any change that breaks this removes it. The organizer can replace a host target with another that meets these rules, or remove it.
- **R28** A membership number is the 4-digit Norwegian archery membership number, and can start with 0. Names can repeat, but a membership number is registered only once in a competition. Archers are listed by name in Norwegian alphabetical order, ignoring case, so Æ, Ø and Å come after Z and aa is sorted as å, then by membership number. A name is one line, with no control characters.
- **R29** The organizer sets the number of targets, and they are numbered 1 to n. The number can change during setup, but a target with archers can't be removed.
- **R30** Any account can create a competition and becomes its organizer. There is no judge role in the system. A competition name is one line, with no control characters.
- **R33** Only a competition's organizer can read it. To anyone else it answers the same as a competition that doesn't exist. An organizer can list their own competitions, newest date first, then by name in R28's order. The list never includes anyone else's.
- **R34** All archers on a target have the same bow type. A host target has the same bow type as the archer it hosts. An assignment that would break this is refused: it never removes a host target.
- **R31** The organizer can delete an archer registered by mistake until the competition's first entry. After that, archers are never deleted. The organizer marks an archer who doesn't show up as DNS, and one who withdraws during the round as DNF.
- **R32** A DNF archer no longer holds back their target (R10). DNF archers are listed below the ranked archers, ordered by total. DNS archers come last, ordered by name. Neither gets a rank number: the rank shows DNF or DNS.

## Technology

Kotlin, Spring Boot and PostgreSQL. React and TypeScript for the pages. Two public GitHub repos: this one for the backend, and a separate one for the pages. This spec covers both. The scoring page keeps working offline, so any shared environment needs HTTPS.

## Work

This spec says what the system does. The work to build it is tracked in [GitHub Issues](https://github.com/Storjord/scoring-backend/issues), and each issue lists the rule ids it covers.
