package no.storjord.scoring.login

import no.storjord.scoring.MockLoginServer
import no.storjord.scoring.PostgresContainer
import no.storjord.scoring.acceptance.Api
import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.context.annotation.Import
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Every app on the host's shared domain is the same site as ours, so SameSite
 * doesn't keep them out. The __Host- prefix stops one from planting a session
 * cookie on ours, such as its own logged-in session (#23). Browsers take a
 * __Host- cookie only if it is Secure, has Path=/ and has no Domain.
 */
@SpringBootTest(webEnvironment = RANDOM_PORT)
@Import(PostgresContainer::class, MockLoginServer::class)
class SessionCookieTest(@LocalServerPort private val port: Int) {

	@Test
	fun `the session cookie is a __Host- cookie that no other site on the domain can set`() {
		val setCookie = assertNotNull(Api(port).login("ada@skive.example").sessionSetCookie())

		val attributes = setCookie.split(';').map { it.trim() }
		assertEquals("__Host-SESSION", attributes.first().substringBefore('='))
		assertTrue(attributes.any { it.equals("Secure", ignoreCase = true) }, setCookie)
		assertTrue(attributes.any { it.equals("Path=/", ignoreCase = true) }, setCookie)
		assertTrue(attributes.none { it.startsWith("Domain=", ignoreCase = true) }, setCookie)
	}
}
