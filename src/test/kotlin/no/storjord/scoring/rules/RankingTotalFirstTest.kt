package no.storjord.scoring.rules

import no.storjord.scoring.rules.BowType.RECURVE
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class RankingTotalFirstTest {

	@Test
	fun `R22 a higher total ranks first even with fewer 10s and 9s`() {
		val steady = Scorecard(Archer("Ada Pil", RECURVE), List(20) { Score(listOf(8, 8, 8)) })
		val oneTen = Scorecard(Archer("Bo Streng", RECURVE), listOf(Score(listOf(10, 0, 0))))

		val names = ranking(RECURVE, listOf(oneTen, steady)).map { it.archer.name }

		assertEquals(listOf("Ada Pil", "Bo Streng"), names)
	}
}
