package no.storjord.scoring.acceptance

import no.storjord.scoring.rules.Archer
import no.storjord.scoring.rules.BowType.COMPOUND
import no.storjord.scoring.rules.BowType.RECURVE
import no.storjord.scoring.rules.Entry
import no.storjord.scoring.rules.Score
import no.storjord.scoring.rules.Scorecard
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class RoundAndArrowsTest {

	private val perfectEnd = Score(listOf(10, 10, 10))

	@Test
	fun `R1 a round of 20 ends has a maximum of 600`() {
		val scorecard = Scorecard(Archer("Ada Pil", RECURVE, "0001"), List(20) { perfectEnd })

		assertEquals(600, scorecard.total)
	}

	@Test
	fun `R1 a scorecard refuses a 21st end`() {
		assertFailsWith<IllegalArgumentException> {
			Scorecard(Archer("Ada Pil", RECURVE, "0001"), List(21) { perfectEnd })
		}
	}

	@Test
	fun `R2 arrow values from 0 to 10 are accepted`() {
		assertEquals(listOf(10, 5, 0), Entry.of(10, 5, 0).arrows)
	}

	@Test
	fun `R2 11 is not a value`() {
		assertFailsWith<IllegalArgumentException> { Entry.of(11, 9, 8) }
	}

	@Test
	fun `R2 a negative number is not a value`() {
		assertFailsWith<IllegalArgumentException> { Entry.of(10, 9, -1) }
	}

	@Test
	fun `R3 an entry is stored from highest to lowest whatever the typed order`() {
		assertEquals(listOf(10, 9, 8), Entry.of(8, 10, 9).arrows)
	}

	@Test
	fun `R3 an entry with 2 arrows is refused`() {
		assertFailsWith<IllegalArgumentException> { Entry.of(10, 9) }
	}

	@Test
	fun `R3 an entry with 4 arrows is refused`() {
		assertFailsWith<IllegalArgumentException> { Entry.of(10, 9, 8, 7) }
	}

	@Test
	fun `R4 recurve and compound use the same calculation`() {
		val ends = listOf(Score(listOf(10, 10, 9)), Score(listOf(9, 8, 0)))

		val recurve = Scorecard(Archer("Ada Pil", RECURVE, "0001"), ends)
		val compound = Scorecard(Archer("Bo Streng", COMPOUND, "0002"), ends)

		assertEquals(46, recurve.total)
		assertEquals(46, compound.total)
	}
}
