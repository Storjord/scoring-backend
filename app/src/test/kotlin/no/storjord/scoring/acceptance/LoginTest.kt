package no.storjord.scoring.acceptance

import no.storjord.scoring.PostgresContainer
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.context.annotation.Import
import org.springframework.web.bind.annotation.RequestMethod
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping
import java.util.UUID
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@SpringBootTest(webEnvironment = RANDOM_PORT)
@Import(PostgresContainer::class)
class LoginTest(
	@LocalServerPort private val port: Int,
	@Value("\${organizer.username}") private val username: String,
	@Value("\${organizer.password}") private val password: String,
	@Autowired @Qualifier("requestMappingHandlerMapping")
	private val handlerMapping: RequestMappingHandlerMapping,
) {

	// Without a login this is 401; with one it is 404, as no competition has this id.
	private val unknownCompetition = "/api/competitions/${UUID.randomUUID()}"

	@Test
	fun `R7 the organizer logs in with the configured username and password`() {
		val api = Api(port)

		val login = api.login(username, password)

		assertEquals(204, login.status)
		assertNotNull(login.sessionCookie())
		assertEquals(404, api.get(unknownCompetition).status)
	}

	@Test
	fun `R7 every api endpoint answers 401 without a login`() {
		// Walks every endpoint the app registers, so a new one can't skip the check.
		val endpoints = handlerMapping.handlerMethods.keys.flatMap { info ->
			val methods = info.methodsCondition.methods.ifEmpty { setOf(RequestMethod.GET) }
			info.patternValues.flatMap { pattern -> methods.map { it.name to pattern } }
		}.filter { (_, pattern) -> pattern.startsWith("/api/") && pattern !in setOf("/api/login", "/api/logout") }
		assertContains(endpoints, "POST" to "/api/competitions")
		assertContains(endpoints, "GET" to "/api/competitions/{id}")

		val notRefused = endpoints.filter { (method, pattern) ->
			val path = pattern.replace(Regex("\\{[^}]+}"), UUID.randomUUID().toString())
			// A valid CSRF token, so only the missing login can refuse the call.
			Api(port).send(method, path, body = emptyMap<String, String>()).status != 401
		}

		assertEquals(emptyList(), notRefused)
	}

	@Test
	fun `R7 a wrong password and an unknown user get the same 401`() {
		val wrongPassword = Api(port).login(username, "not-the-password")
		val unknownUser = Api(port).login("nobody-by-this-name", password)

		assertEquals(401, wrongPassword.status)
		assertEquals(401, unknownUser.status)
		assertEquals(wrongPassword.body, unknownUser.body)
		assertNull(wrongPassword.sessionCookie())
		assertNull(unknownUser.sessionCookie())
	}

	@Test
	fun `R7 the session cookie is HttpOnly, SameSite Strict and Secure`() {
		// Tests are not local runs, so the cookie must be Secure.
		val setCookie = assertNotNull(Api(port).login(username, password).sessionSetCookie())
		val attributes = setCookie.split(';').map { it.trim().lowercase() }

		assertContains(attributes, "httponly")
		assertContains(attributes, "samesite=strict")
		assertContains(attributes, "secure")
	}

	@Test
	fun `R7 logging in gives a new session id`() {
		val api = Api(port)
		api.login(username, password)
		val before = assertNotNull(api.sessionCookie)

		api.login(username, password)
		val after = assertNotNull(api.sessionCookie)

		assertNotEquals(before, after)
		assertEquals(401, Api(port).apply { sessionCookie = before }.get(unknownCompetition).status)
		assertEquals(404, Api(port).apply { sessionCookie = after }.get(unknownCompetition).status)
	}

	@Test
	fun `R7 logging out ends the session`() {
		val api = Api(port)
		api.login(username, password)

		assertEquals(204, api.logout().status)

		assertEquals(401, api.get(unknownCompetition).status)
	}

	@Test
	fun `R7 login without a CSRF token is refused`() {
		val login = Api(port).login(username, password, csrfHeader = false)

		assertEquals(403, login.status)
		assertNull(login.sessionCookie())
	}

	@Test
	fun `R7 a state-changing call without a CSRF token is refused`() {
		val api = Api(port)
		api.login(username, password)

		val create = api.post(
			"/api/competitions",
			mapOf("name" to "Vinterstevnet", "date" to "2027-01-16"),
			csrfHeader = false,
		)

		assertEquals(403, create.status)
	}

	@Test
	fun `R7 the CSRF cookie can be read by the frontend`() {
		// The frontend copies the token into the X-XSRF-TOKEN header, so it must not be HttpOnly.
		val setCookie = Api(port).get(unknownCompetition).setCookies().single { it.startsWith("XSRF-TOKEN=") }

		assertTrue(setCookie.split(';').none { it.trim().equals("HttpOnly", ignoreCase = true) })
	}
}
