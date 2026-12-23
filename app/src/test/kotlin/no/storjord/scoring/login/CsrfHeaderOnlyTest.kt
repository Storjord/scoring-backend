package no.storjord.scoring.login

import no.storjord.scoring.MockLoginServer
import no.storjord.scoring.PostgresContainer
import no.storjord.scoring.acceptance.Api
import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.context.annotation.Import
import java.net.URI
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpRequest.BodyPublishers
import java.net.http.HttpResponse.BodyHandlers
import java.util.Base64
import kotlin.test.assertEquals

/**
 * Another app on the host's shared domain can plant an XSRF-TOKEN cookie whose
 * value it knows, and post a form to us that the browser sends with our session
 * cookie (ADR 0003). It can't set a header on a call to another origin without
 * CORS, so the token counts only in the X-XSRF-TOKEN header, never as a form field.
 */
@SpringBootTest(webEnvironment = RANDOM_PORT)
@Import(PostgresContainer::class, MockLoginServer::class)
class CsrfHeaderOnlyTest(@LocalServerPort private val port: Int) {

	@Test
	fun `a CSRF token sent as a form field is refused`() {
		val api = Api(port)
		api.login("ada@skive.example")
		api.get("/api/me")
		val token = checkNotNull(api.csrfToken)

		// The form field Spring would take: the token XOR-masked, here with zeros.
		val bytes = token.toByteArray()
		val masked = Base64.getUrlEncoder().encodeToString(ByteArray(bytes.size) + bytes)
		val form = HttpRequest.newBuilder(URI.create("http://localhost:$port/api/logout"))
			.header("Content-Type", "application/x-www-form-urlencoded")
			.header("Cookie", "${api.sessionCookie}; XSRF-TOKEN=$token")
			.POST(BodyPublishers.ofString("_csrf=" + URLEncoder.encode(masked, Charsets.UTF_8)))
			.build()

		val response = HttpClient.newHttpClient().send(form, BodyHandlers.discarding())

		assertEquals(403, response.statusCode())
		assertEquals(200, api.get("/api/me").status, "The form post must not have logged the account out")
	}
}
