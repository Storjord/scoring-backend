package no.storjord.scoring.rules

import com.ibm.icu.text.Collator
import com.ibm.icu.util.ULocale

/** One archer's row in a ranking. */
data class Place(val archer: Archer, val total: Int, val tens: Int, val nines: Int, val place: Int)

/** Higher total first, then most 10s, then most 9s (R22, R23). */
private val bestFirst = compareByDescending<Place> { it.total }
	.thenByDescending { it.tens }
	.thenByDescending { it.nines }

/**
 * Norwegian alphabetical order, ignoring case, so Æ, Ø and Å come after Z (R28).
 * The same ICU locale as the archer table's collation, so both lists agree.
 */
private val norwegian = Collator.getInstance(ULocale("nb-NO-u-ks-level2")).freeze()

/** Archers still tied are listed by name, then membership number, in R28's order (R23). */
private val byName = compareBy<Place, String>(norwegian) { it.archer.name }.thenBy { it.archer.membershipNumber }

/**
 * R22, R23. Archers still tied share a place, listed by name and membership number,
 * and the next archer skips it: 1, 1, 3.
 */
fun ranking(bowType: BowType, scorecards: List<Scorecard>): List<Place> {
	val unplaced = scorecards.filter { it.archer.bowType == bowType }.map { card ->
		val arrows = card.ends.flatMap { it.arrows }
		Place(card.archer, card.total, arrows.filter { it == 10 }.size, arrows.filter { it == 9 }.size, place = 0)
	}
	return unplaced
		.map { row -> row.copy(place = 1 + unplaced.filter { bestFirst.compare(it, row) < 0 }.size) }
		.sortedWith(bestFirst.then(byName))
}
