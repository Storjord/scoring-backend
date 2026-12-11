package no.storjord.scoring.login

import no.storjord.scoring.PostgresContainer
import no.storjord.scoring.acceptance.Api
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.context.annotation.Import
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@SpringBootTest(webEnvironment = RANDOM_PORT)
@Import(PostgresContainer::class)
class LoginCsrfTest(
	@LocalServerPort private val port: Int,
	@Value("\${organizer.username}") private val username: String,
	@Value("\${organizer.password}") private val password: String,
) {

	private val unknownCompetition = "/api/competitions/${UUID.randomUUID()}"

	@Test
	fun `R7 logging in replaces the CSRF token`() {
		// A token planted in the browser before login doesn't outlive it, and the
		// login response carries the new one, so the next POST can send it at once.
		val api = Api(port)
		val before = assertNotNull(api.get(unknownCompetition).cookieValue("XSRF-TOKEN"))

		val tokens = api.login(username, password).setCookies()
			.filter { it.startsWith("XSRF-TOKEN=") }
			.map { it.substringBefore(';').substringAfter('=') }
		val after = tokens.last()

		assertTrue(after.isNotEmpty(), "No new token in $tokens")
		assertNotEquals(before, after)
	}

	@Test
	fun `R7 a call without a login opens no session`() {
		val response = Api(port).get(unknownCompetition)

		assertEquals(401, response.status)
		assertNull(response.sessionCookie())
	}
}
