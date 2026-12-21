package no.storjord.scoring.login

import no.storjord.scoring.MockLoginServer
import no.storjord.scoring.PostgresContainer
import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.context.annotation.Import
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse.BodyHandlers
import java.util.UUID
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * In a deployment a proxy ends HTTPS and calls the app over plain HTTP, saying
 * so in X-Forwarded-Proto. The app must still mark its cookies Secure.
 */
@SpringBootTest(webEnvironment = RANDOM_PORT)
@Import(PostgresContainer::class, MockLoginServer::class)
class ProxyTest(@LocalServerPort private val port: Int) {

	@Test
	fun `R7 the CSRF cookie is Secure behind a proxy that ends HTTPS`() {
		val request = HttpRequest.newBuilder(URI.create("http://localhost:$port/api/competitions/${UUID.randomUUID()}"))
			.header("X-Forwarded-Proto", "https")
			.build()

		val response = HttpClient.newHttpClient().send(request, BodyHandlers.discarding())

		val cookies = response.headers().allValues("Set-Cookie")
		val csrfCookie = assertNotNull(cookies.firstOrNull { it.startsWith("XSRF-TOKEN=") })
		assertTrue(csrfCookie.split(';').any { it.trim().equals("Secure", ignoreCase = true) }, csrfCookie)
	}
}
