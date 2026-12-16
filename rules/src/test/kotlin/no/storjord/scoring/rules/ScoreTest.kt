package no.storjord.scoring.rules

import no.storjord.scoring.rules.BowType.RECURVE
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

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
	fun `R2 a score keeps its arrows when the caller's list changes`() {
		val arrows = mutableListOf(10, 9, 8)
		val score = Score(arrows)

		arrows[0] = 11

		assertEquals(listOf(10, 9, 8), score.arrows)
	}

	@Test
	fun `R3 scores with different arrows differ`() {
		val score = Score(listOf(10, 9, 8))
		val other = Score(listOf(10, 9, 7))

		assertNotEquals(score, other)
		assertNotEquals(score.hashCode(), other.hashCode())
	}

	@Test
	fun `R3 a score shows its arrows highest first`() {
		assertEquals("Score([10, 9, 8])", Score(listOf(10, 9, 8)).toString())
	}

	@Test
	fun `R1 a scorecard keeps 20 ends when the caller's list grows`() {
		val ends = MutableList(20) { Score(listOf(10, 10, 10)) }
		val scorecard = Scorecard(Archer("Ada Pil", RECURVE, "0001"), ends)

		ends += Score(listOf(10, 10, 10))

		assertEquals(600, scorecard.total)
	}
}
