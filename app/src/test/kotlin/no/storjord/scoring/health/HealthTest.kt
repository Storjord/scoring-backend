package no.storjord.scoring.health

import no.storjord.scoring.MockLoginServer
import no.storjord.scoring.PostgresContainer
import no.storjord.scoring.acceptance.Api
import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.context.annotation.Import
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.net.http.HttpResponse.BodyHandlers
import kotlin.test.assertEquals

/**
 * The host sends traffic to a new version only once its health check passes
 * (#23). Anyone can call it, so it shows nothing but the status.
 */
@SpringBootTest(webEnvironment = RANDOM_PORT)
@Import(PostgresContainer::class, MockLoginServer::class)
class HealthTest(@LocalServerPort private val port: Int) {

	private fun get(path: String): HttpResponse<String> =
		HttpClient.newHttpClient().send(
			HttpRequest.newBuilder(URI.create("http://localhost:$port$path")).build(),
			BodyHandlers.ofString(),
		)

	@Test
	fun `health answers without a login and shows only the status`() {
		val response = get("/actuator/health")

		assertEquals(200, response.statusCode())
		assertEquals("""{"status":"UP"}""", response.body())
	}

	@Test
	fun `no other actuator endpoint is exposed, even to an account`() {
		// Without a login every other path answers 401, exposed or not, so log in.
		val api = Api(port)
		api.login("ada@skive.example")

		listOf("/actuator/env", "/actuator/beans", "/actuator/info", "/actuator/health/db").forEach {
			assertEquals(404, api.get(it).status, it)
		}
	}
}
