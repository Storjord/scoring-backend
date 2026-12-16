package no.storjord.scoring.acceptance

import no.storjord.scoring.rules.Archer
import no.storjord.scoring.rules.BowType
import no.storjord.scoring.rules.BowType.COMPOUND
import no.storjord.scoring.rules.BowType.RECURVE
import no.storjord.scoring.rules.Place
import no.storjord.scoring.rules.Score
import no.storjord.scoring.rules.Scorecard
import no.storjord.scoring.rules.ranking
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class RankingTest {

	@Test
	fun `R22 a ranking is ordered by total score`() {
		val low = scorecard("Ada Pil", RECURVE, 8 to 60)
		val high = scorecard("Bo Streng", RECURVE, 9 to 60)

		val names = ranking(RECURVE, listOf(low, high)).map { it.archer.name }

		assertEquals(listOf("Bo Streng", "Ada Pil"), names)
	}

	@Test
	fun `R22 recurve and compound have separate rankings`() {
		val recurve = scorecard("Ada Pil", RECURVE, 8 to 60)
		val compound = scorecard("Bo Streng", COMPOUND, 9 to 60)

		val names = ranking(RECURVE, listOf(recurve, compound)).map { it.archer.name }

		assertEquals(listOf("Ada Pil"), names)
	}

	@Test
	fun `R23 ties are broken by most 10s then most 9s`() {
		// The worked example in the spec. All three total 550.
		val archerA = scorecard("Archer A", RECURVE, 10 to 22, 9 to 26, 8 to 12)
		val archerB = scorecard("Archer B", RECURVE, 10 to 22, 9 to 27, 8 to 10, 7 to 1)
		val archerC = scorecard("Archer C", RECURVE, 10 to 23, 9 to 24, 8 to 13)

		val places = ranking(RECURVE, listOf(archerA, archerB, archerC))

		assertEquals(
			listOf(
				Place(archerC.archer, total = 550, tens = 23, nines = 24, place = 1),
				Place(archerB.archer, total = 550, tens = 22, nines = 27, place = 2),
				Place(archerA.archer, total = 550, tens = 22, nines = 26, place = 3),
			),
			places,
		)
	}

	@Test
	fun `R23 archers still tied share the place and the next archer skips it`() {
		val first = scorecard("Ada Pil", RECURVE, 10 to 30, 9 to 30)
		val alsoFirst = scorecard("Bo Streng", RECURVE, 10 to 30, 9 to 30)
		val third = scorecard("Cy Kogger", RECURVE, 9 to 60)

		val places = ranking(RECURVE, listOf(third, first, alsoFirst)).map { it.place }

		assertEquals(listOf(1, 1, 3), places)
	}

	@Test
	fun `R23 tied archers are listed by name in Norwegian order, ignoring case`() {
		val tied = listOf("Åse", "Øystein", "Zara", "anna", "Æsa", "Bo")
			.map { scorecard(it, RECURVE, 10 to 30, 9 to 30) }

		val names = ranking(RECURVE, tied).map { it.archer.name }

		assertEquals(listOf("anna", "Bo", "Zara", "Æsa", "Øystein", "Åse"), names)
	}

	@Test
	fun `R23 tied archers are listed word by word, so a space or hyphen comes before any letter`() {
		val tied = listOf("Annabel Fjær", "Anna Pil", "Anna-Lise Bu")
			.map { scorecard(it, RECURVE, 10 to 30, 9 to 30) }

		val names = ranking(RECURVE, tied).map { it.archer.name }

		assertEquals(listOf("Anna Pil", "Anna-Lise Bu", "Annabel Fjær"), names)
	}

	@Test
	fun `R23 tied archers with the same name, ignoring case, are listed by membership number`() {
		val tied = listOf("ada pil" to "0003", "Ada Pil" to "0002", "Ada Pil" to "0001")
			.map { (name, number) -> scorecard(name, RECURVE, 10 to 30, 9 to 30, membershipNumber = number) }

		val numbers = ranking(RECURVE, tied).map { it.archer.membershipNumber }

		assertEquals(listOf("0001", "0002", "0003"), numbers)
	}

	/** A full round of 60 arrows from counts such as `10 to 22` (twenty-two 10s), shot high to low. */
	private fun scorecard(
		name: String,
		bowType: BowType,
		vararg counts: Pair<Int, Int>,
		membershipNumber: String = "0001",
	): Scorecard {
		val arrows = counts.flatMap { (value, count) -> List(count) { value } }.sortedDescending()
		require(arrows.size == 60) { "A round is 60 arrows, got ${arrows.size}" }
		return Scorecard(Archer(name, bowType, membershipNumber), arrows.chunked(3).map(::Score))
	}
}
