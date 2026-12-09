package no.storjord.scoring.acceptance

import no.storjord.scoring.rules.Comparison.Dispute
import no.storjord.scoring.rules.Comparison.Settled
import no.storjord.scoring.rules.Entry
import no.storjord.scoring.rules.Score
import no.storjord.scoring.rules.compareEntries
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

/**
 * The R13, R14 and first three R15 tests are rows of the worked examples in the spec.
 * The "phone A alone" and "phone B alone" tests cover R15's "at least one is offline confirmed".
 */
class ComparingEntriesTest {

	private val m = 0

	@Test
	fun `R13 matching entries settle the end with that score`() {
		val result = compareEntries(Entry.of(10, 9, 8), Entry.of(8, 10, 9))

		assertEquals(Settled(Score(listOf(10, 9, 8))), result)
	}

	@Test
	fun `R14 entries that differ with neither offline confirmed are a dispute`() {
		val result = compareEntries(Entry.of(10, 9, 8), Entry.of(10, 9, 9))

		assertEquals(Dispute, result)
	}

	@Test
	fun `R15 lower value in each arrow position counts`() {
		val result = compareEntries(
			Entry.of(10, 9, 8, offlineConfirmed = true),
			Entry.of(9, 9, 9, offlineConfirmed = true),
		)

		assertEquals(Settled(Score(listOf(9, 9, 8))), result)
		assertEquals(26, (result as Settled).score.total)
	}

	@Test
	fun `R15 positions are compared after sorting each entry high to low`() {
		val result = compareEntries(
			Entry.of(10, 10, 8, offlineConfirmed = true),
			Entry.of(10, 9, 9, offlineConfirmed = true),
		)

		assertEquals(Settled(Score(listOf(10, 9, 8))), result)
		assertEquals(27, (result as Settled).score.total)
	}

	@Test
	fun `R15 a miss counts as 0 in the lower value rule`() {
		val result = compareEntries(
			Entry.of(10, 9, m, offlineConfirmed = true),
			Entry.of(10, 8, 7, offlineConfirmed = true),
		)

		assertEquals(Settled(Score(listOf(10, 8, m))), result)
		assertEquals(18, (result as Settled).score.total)
	}

	@Test
	fun `R15 phone A alone offline confirmed is enough for the lower value rule`() {
		val result = compareEntries(
			Entry.of(9, 9, 9, offlineConfirmed = true),
			Entry.of(10, 9, 8),
		)

		assertEquals(Settled(Score(listOf(9, 9, 8))), result)
	}

	@Test
	fun `R15 phone B alone offline confirmed is enough for the lower value rule`() {
		val result = compareEntries(
			Entry.of(10, 9, 8),
			Entry.of(9, 9, 9, offlineConfirmed = true),
		)

		assertEquals(Settled(Score(listOf(9, 9, 8))), result)
	}
}
