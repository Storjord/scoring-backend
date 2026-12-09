package no.storjord.scoring.rules

enum class BowType { RECURVE, COMPOUND }

data class Archer(val name: String, val bowType: BowType)

/** The 3 arrow values one phone recorded for one archer in one end. */
class Entry private constructor(val arrows: List<Int>, val offlineConfirmed: Boolean) {
	companion object {
		@Suppress("UnusedParameter")
		fun of(vararg arrows: Int, offlineConfirmed: Boolean = false): Entry = TODO("R2, R3")
	}
}

/** The score of a settled end, arrows from highest to lowest. */
data class Score(val arrows: List<Int>) {
	val total: Int get() = TODO("R1")
}

sealed interface Comparison {
	data class Settled(val score: Score) : Comparison
	data object Dispute : Comparison
}

@Suppress("UnusedParameter")
fun compareEntries(phoneA: Entry, phoneB: Entry): Comparison = TODO("R13, R14, R15")

/** All settled ends for one archer. */
class Scorecard(val archer: Archer, val ends: List<Score>) {
	val total: Int get() = TODO("R1, R4")
}

data class Place(val archer: Archer, val total: Int, val tens: Int, val nines: Int, val place: Int)

@Suppress("UnusedParameter")
fun ranking(bowType: BowType, scorecards: List<Scorecard>): List<Place> = TODO("R22, R23")
