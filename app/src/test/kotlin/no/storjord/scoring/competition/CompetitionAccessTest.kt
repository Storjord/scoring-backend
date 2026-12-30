package no.storjord.scoring.competition

import no.storjord.scoring.MockLoginServer
import no.storjord.scoring.PostgresContainer
import no.storjord.scoring.acceptance.Api
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.context.annotation.Import
import kotlin.test.assertEquals

@SpringBootTest(webEnvironment = RANDOM_PORT)
@Import(PostgresContainer::class, MockLoginServer::class)
class CompetitionAccessTest(
	@LocalServerPort private val port: Int,
) {

	private lateinit var api: Api

	@BeforeEach
	fun logIn() {
		api = Api(port)
		api.login("ada@skive.example")
		assertEquals(200, api.get("/api/me").status)
	}

	@Test
	fun `R30 a competition name of up to 100 characters is accepted, a longer one refused`() {
		fun create(name: String) = api.post("/api/competitions", mapOf("name" to name, "date" to "2027-01-16")).status

		assertEquals(201, create("x".repeat(100)))
		assertEquals(400, create("x".repeat(101)))
	}

	@Test
	fun `R30 a competition name with a control character is refused`() {
		fun create(name: String) = api.post("/api/competitions", mapOf("name" to name, "date" to "2027-01-16")).status

		assertEquals(400, create("Vinter\u0000stevnet"))
		assertEquals(400, create("Vinter\nstevnet"))
		assertEquals(400, create("Vinter\tstevnet"))
	}

	@Test
	fun `R33 competitions with the same date and name, ignoring case, are listed by id`() {
		val cato = Api(port)
		cato.login("ada@skive.example", sub = "sub-lists-ties")
		val ids = List(8) { if (it % 2 == 0) "Vinterstevnet" else "vinterstevnet" }.map {
			cato.post("/api/competitions", mapOf("name" to it, "date" to "2027-01-16")).json()["id"].asString()
		}

		assertEquals(ids.sorted(), cato.get("/api/competitions").json().toList().map { it["id"].asString() })
	}
}
