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
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull

@SpringBootTest(webEnvironment = RANDOM_PORT)
@Import(PostgresContainer::class)
class LoginCsrfTest(
	@LocalServerPort private val port: Int,
	@Value("\${admin.username}") private val username: String,
	@Value("\${admin.password}") private val password: String,
) {

	@Test
	fun `R7 logging in replaces the CSRF token`() {
		// A token planted in the browser before login doesn't outlive it.
		val api = Api(port)
		val before = assertNotNull(api.get("/api/competitions/${UUID.randomUUID()}").cookieValue("XSRF-TOKEN"))

		val after = assertNotNull(api.login(username, password).cookieValue("XSRF-TOKEN"))

		assertNotEquals(before, after)
	}
}
