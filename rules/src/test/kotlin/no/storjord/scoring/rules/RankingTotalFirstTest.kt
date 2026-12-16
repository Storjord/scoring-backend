package no.storjord.scoring.rules

import no.storjord.scoring.rules.BowType.RECURVE
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class RankingTotalFirstTest {

	@Test
	fun `R22 a higher total ranks first even with fewer 10s and 9s`() {
		val steady = Scorecard(Archer("Ada Pil", RECURVE, "0001"), List(20) { Score(listOf(8, 8, 8)) })
		val oneTen = Scorecard(Archer("Bo Streng", RECURVE, "0002"), listOf(Score(listOf(10, 0, 0))))

		val names = ranking(RECURVE, listOf(oneTen, steady)).map { it.archer.name }

		assertEquals(listOf("Ada Pil", "Bo Streng"), names)
	}

	@Test
	fun `R23 archers who share a place are listed by name`() {
		val ends = List(20) { Score(listOf(9, 9, 9)) }
		val cards = listOf("Cy Fjær", "Ada Pil", "Bo Streng").map { Scorecard(Archer(it, RECURVE, "0001"), ends) }

		val names = ranking(RECURVE, cards).map { it.archer.name }

		assertEquals(listOf("Ada Pil", "Bo Streng", "Cy Fjær"), names)
	}
}
