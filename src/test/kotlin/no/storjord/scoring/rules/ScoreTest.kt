package no.storjord.scoring.rules

import no.storjord.scoring.rules.BowType.RECURVE
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ScoreTest {

	@Test
	fun `R2 a score refuses 11`() {
		assertFailsWith<IllegalArgumentException> { Score(listOf(11, 9, 8)) }
	}

	@Test
	fun `R3 a score refuses 4 arrows`() {
		assertFailsWith<IllegalArgumentException> { Score(listOf(10, 10, 10, 10)) }
	}

	@Test
	fun `R3 a score refuses arrows that are not highest first`() {
		assertFailsWith<IllegalArgumentException> { Score(listOf(8, 9, 10)) }
	}

	@Test
	fun `R1 a scorecard keeps 20 ends when the caller's list grows`() {
		val ends = MutableList(20) { Score(listOf(10, 10, 10)) }
		val scorecard = Scorecard(Archer("Ada Pil", RECURVE), ends)

		ends += Score(listOf(10, 10, 10))

		assertEquals(600, scorecard.total)
	}
}
