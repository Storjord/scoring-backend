package no.storjord.scoring.rules

private const val ARROWS_PER_END = 3
private val ARROW_VALUES = 0..10

/** The 3 arrow values one phone recorded for one archer in one end, highest first (R2, R3). */
class Entry private constructor(val arrows: List<Int>, val offlineConfirmed: Boolean) {
	companion object {
		fun of(vararg arrows: Int, offlineConfirmed: Boolean = false): Entry {
			val sorted = arrows.sortedDescending()
			requireOneEnd(sorted)
			return Entry(sorted, offlineConfirmed)
		}
	}
}

/** The 3 arrow values that count for a settled end, highest first. */
class Score(arrows: List<Int>) {
	/** A copy, so a change to the caller's list can't break R2 or R3 later. */
	val arrows: List<Int> = arrows.toList()

	init {
		requireOneEnd(this.arrows)
		require(this.arrows == this.arrows.sortedDescending()) { "${this.arrows} is not highest first" }
	}

	val total: Int get() = arrows.sum()

	override fun equals(other: Any?): Boolean = other is Score && other.arrows == arrows

	override fun hashCode(): Int = arrows.hashCode()

	override fun toString(): String = "Score($arrows)"
}

/** R2, R3. */
private fun requireOneEnd(arrows: List<Int>) {
	require(arrows.size == ARROWS_PER_END) { "${arrows.size} arrows" }
	arrows.forEach { require(it in ARROW_VALUES) { "$it is not a value" } }
}

sealed interface Comparison {
	data class Settled(val score: Score) : Comparison
	data object Dispute : Comparison
}

/** R13 to R15. */
fun compareEntries(phoneA: Entry, phoneB: Entry): Comparison = when {
	phoneA.arrows == phoneB.arrows -> Comparison.Settled(Score(phoneA.arrows))
	phoneA.offlineConfirmed || phoneB.offlineConfirmed ->
		Comparison.Settled(Score(phoneA.arrows.zip(phoneB.arrows, ::minOf)))
	else -> Comparison.Dispute
}
