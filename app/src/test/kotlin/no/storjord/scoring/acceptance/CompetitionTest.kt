package no.storjord.scoring.acceptance

import no.storjord.scoring.MockLoginServer
import no.storjord.scoring.PostgresContainer
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.context.annotation.Import
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

@SpringBootTest(webEnvironment = RANDOM_PORT)
@Import(PostgresContainer::class, MockLoginServer::class)
class CompetitionTest(
	@LocalServerPort private val port: Int,
) {

	private lateinit var api: Api

	@BeforeEach
	fun logIn() {
		api = Api(port)
		api.login("ada@skive.example", "Ada Pil")
		assertEquals(200, api.get("/api/me").status)
	}

	@Test
	fun `R30 the organizer creates a competition with a name and a date`() {
		val created = api.post("/api/competitions", mapOf("name" to "Vinterstevnet", "date" to "2027-01-16"))

		assertEquals(201, created.status)
		val location = assertNotNull(created.location)
		val loaded = api.get(location)
		assertEquals(200, loaded.status)
		val competition = loaded.json()
		assertEquals(location.substringAfterLast('/'), competition["id"].asString())
		assertEquals("Vinterstevnet", competition["name"].asString())
		assertEquals("2027-01-16", competition["date"].asString())
		assertEquals(created.json(), competition)
	}

	@Test
	fun `R30 whoever creates a competition becomes its organizer`() {
		val created = api.post("/api/competitions", mapOf("name" to "Hostcupen", "date" to "2027-10-02"))

		// Until accounts are stored (#27 PR 2), the organizer is Google's id for the account.
		assertEquals("sub-ada@skive.example", created.json()["organizer"].asString())
		assertEquals("sub-ada@skive.example", api.get(assertNotNull(created.location)).json()["organizer"].asString())
	}

	@Test
	fun `R33 another account's competition is not found`() {
		val created = api.post("/api/competitions", mapOf("name" to "Hostcupen", "date" to "2027-10-02"))
		val other = Api(port)
		other.login("bo@skive.example", "Bo Blink")

		assertEquals(404, other.get(assertNotNull(created.location)).status)
	}

	@Test
	fun `R30 a competition needs a name and a date`() {
		val invalid = listOf(
			mapOf("name" to "", "date" to "2027-01-16"),
			mapOf("name" to "   ", "date" to "2027-01-16"),
			mapOf("date" to "2027-01-16"),
			mapOf("name" to "Vinterstevnet"),
			mapOf("name" to "Vinterstevnet", "date" to "2027-13-40"),
		)

		val statuses = invalid.map { api.post("/api/competitions", it).status }

		assertEquals(List(invalid.size) { 400 }, statuses)
	}

	@Test
	fun `R30 a competition that doesn't exist is not found`() {
		assertEquals(404, api.get("/api/competitions/${UUID.randomUUID()}").status)
	}
}
