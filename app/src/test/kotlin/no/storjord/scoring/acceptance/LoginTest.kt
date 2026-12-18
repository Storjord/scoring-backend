package no.storjord.scoring.acceptance

import no.storjord.scoring.MockLoginServer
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
import java.net.URI
import java.util.UUID
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

// The allowlist in the test settings: ada@skive.example and Bo@Skive.Example.
@SpringBootTest(webEnvironment = RANDOM_PORT)
@Import(PostgresContainer::class, MockLoginServer::class)
class LoginTest(
	@LocalServerPort private val port: Int,
	@Value("\${frontend.url}") private val frontendUrl: String,
	@Autowired @Qualifier("requestMappingHandlerMapping")
	private val handlerMapping: RequestMappingHandlerMapping,
) {

	private val refused get() = "$frontendUrl/?login=refused"

	private fun Api.isLoggedIn() = get("/api/me").status == 200

	@Test
	fun `R7 an account on the allowlist logs in with Google and lands on the frontend`() {
		val api = Api(port)

		val login = api.login("ada@skive.example", "Ada Pil")

		assertEquals(302, login.status)
		assertEquals(frontendUrl, login.location)
		assertTrue(api.isLoggedIn())
	}

	@Test
	fun `R7 me shows the account's name and email`() {
		val api = Api(port)
		api.login("ada@skive.example", "Ada Pil")

		val me = api.get("/api/me")

		assertEquals(200, me.status)
		assertEquals("Ada Pil", me.json()["name"].asString())
		assertEquals("ada@skive.example", me.json()["email"].asString())
	}

	@Test
	fun `R7 an account Google sends no name for is shown by its email`() {
		val api = Api(port)
		api.login("ada@skive.example", name = null)

		assertEquals("ada@skive.example", api.get("/api/me").json()["name"].asString())
	}

	@Test
	fun `R7 the allowlist ignores letter case`() {
		val ada = Api(port)
		val bo = Api(port)

		ada.login("ADA@Skive.Example")
		bo.login("bo@skive.example")

		assertTrue(ada.isLoggedIn())
		assertTrue(bo.isLoggedIn())
	}

	@Test
	fun `R7 an email not on the allowlist is refused`() {
		val api = Api(port)

		val login = api.login("cy@skive.example")

		assertEquals(302, login.status)
		assertEquals(refused, login.location)
		assertEquals(401, api.get("/api/me").status)
	}

	@Test
	fun `R7 an email Google hasn't verified is refused`() {
		val api = Api(port)

		val login = api.login("ada@skive.example", emailVerified = false)

		assertEquals(refused, login.location)
		assertEquals(401, api.get("/api/me").status)
	}

	@Test
	fun `R7 a login cancelled at Google is refused`() {
		val api = Api(port)
		val atGoogle = URI.create(assertNotNull(api.startLogin().location))
		val state = atGoogle.query.split('&').single { it.startsWith("state=") }.substringAfter('=')

		val callback = api.get("/login/oauth2/code/google?error=access_denied&state=$state")

		assertEquals(refused, callback.location)
		assertEquals(401, api.get("/api/me").status)
	}

	@Test
	fun `R7 a login this browser didn't start is refused`() {
		// The state ties Google's answer to the browser that asked, so an attacker
		// can't log someone else in to the attacker's account.
		val api = Api(port)
		api.startLogin()

		val callback = api.get("/login/oauth2/code/google?code=planted-code&state=planted-state")

		assertEquals(refused, callback.location)
		assertEquals(401, api.get("/api/me").status)
	}

	@Test
	fun `R7 every api endpoint answers 401 without a login`() {
		// Walks every endpoint the app registers, so a new one can't skip the check.
		val endpoints = handlerMapping.handlerMethods.keys.flatMap { info ->
			val methods = info.methodsCondition.methods.ifEmpty { setOf(RequestMethod.GET) }
			info.patternValues.flatMap { pattern -> methods.map { it.name to pattern } }
		}.filter { (_, pattern) -> pattern.startsWith("/api/") && pattern != "/api/logout" }
		assertContains(endpoints, "POST" to "/api/competitions")
		assertContains(endpoints, "GET" to "/api/competitions/{id}")
		assertContains(endpoints, "GET" to "/api/me")

		val notRefused = endpoints.filter { (method, pattern) ->
			val path = pattern.replace(Regex("\\{[^}]+}"), UUID.randomUUID().toString())
			// A valid CSRF token, so only the missing login can refuse the call.
			Api(port).send(method, path, body = emptyMap<String, String>()).status != 401
		}

		assertEquals(emptyList(), notRefused)
	}

	@Test
	fun `R7 the session cookie is HttpOnly, SameSite Lax and Secure`() {
		// Lax, as a Strict cookie isn't sent on Google's redirect back to the app.
		// Tests are not local runs, so the cookie must be Secure.
		val setCookie = assertNotNull(Api(port).login("ada@skive.example").sessionSetCookie())
		val attributes = setCookie.split(';').map { it.trim().lowercase() }

		assertContains(attributes, "httponly")
		assertContains(attributes, "samesite=lax")
		assertContains(attributes, "secure")
	}

	@Test
	fun `R7 logging in gives a new session id`() {
		val api = Api(port)
		api.login("ada@skive.example")
		val before = assertNotNull(api.sessionCookie)

		api.login("ada@skive.example")
		val after = assertNotNull(api.sessionCookie)

		assertNotEquals(before, after)
		assertEquals(401, Api(port).apply { sessionCookie = before }.get("/api/me").status)
		assertEquals(200, Api(port).apply { sessionCookie = after }.get("/api/me").status)
	}

	@Test
	fun `R7 logging out ends the session`() {
		val api = Api(port)
		api.login("ada@skive.example")

		assertEquals(204, api.logout().status)

		assertEquals(401, api.get("/api/me").status)
	}

	@Test
	fun `R7 logging in replaces the CSRF token`() {
		// A token planted in the browser before login doesn't outlive it.
		val api = Api(port)
		api.get("/api/me")
		val planted = assertNotNull(api.csrfToken)

		api.login("ada@skive.example")
		api.csrfToken = planted
		val create = api.post("/api/competitions", mapOf("name" to "Vinterstevnet", "date" to "2027-01-16"))

		assertEquals(403, create.status)
	}

	@Test
	fun `R7 a state-changing call without a CSRF token is refused`() {
		val api = Api(port)
		api.login("ada@skive.example")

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
		val setCookie = Api(port).get("/api/me").setCookies().single { it.startsWith("XSRF-TOKEN=") }

		assertTrue(setCookie.split(';').none { it.trim().equals("HttpOnly", ignoreCase = true) })
	}
}
