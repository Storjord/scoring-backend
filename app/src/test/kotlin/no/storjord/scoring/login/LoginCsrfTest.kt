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
import kotlin.test.assertNull

@SpringBootTest(webEnvironment = RANDOM_PORT)
@Import(PostgresContainer::class, MockLoginServer::class)
class LoginCsrfTest(@LocalServerPort private val port: Int) {

	@Test
	fun `R7 a call without a login opens no session`() {
		val response = Api(port).get("/api/me")

		assertEquals(401, response.status)
		assertNull(response.sessionCookie())
	}
}
