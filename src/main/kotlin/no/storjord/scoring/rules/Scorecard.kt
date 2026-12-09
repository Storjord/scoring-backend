package no.storjord.scoring.rules

private const val ENDS_PER_ROUND = 20

/** All 20 ends for one archer. During the round it holds the ends settled so far (R1, R4). */
class Scorecard(val archer: Archer, ends: List<Score>) {
	val ends: List<Score> = ends.toList()

	init {
		require(this.ends.size <= ENDS_PER_ROUND) { "A round is $ENDS_PER_ROUND ends, got ${this.ends.size}" }
	}

	val total: Int get() = ends.sumOf { it.total }
}
