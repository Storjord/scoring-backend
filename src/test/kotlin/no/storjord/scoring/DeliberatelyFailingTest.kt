package no.storjord.scoring

import kotlin.test.Test
import kotlin.test.assertEquals

class DeliberatelyFailingTest {
	@Test
	fun `fails on purpose`() {
		assertEquals(2, 1 + 2)
	}
}
