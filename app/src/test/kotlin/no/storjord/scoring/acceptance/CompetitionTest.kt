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

		assertEquals("Ada Pil", created.json()["organizer"].asString())
		assertEquals("Ada Pil", api.get(assertNotNull(created.location)).json()["organizer"].asString())
	}

	@Test
	fun `R30 the organizer is shown by the name from the account's latest login`() {
		val created = api.post("/api/competitions", mapOf("name" to "Hostcupen", "date" to "2027-10-02"))
		val again = Api(port)
		again.login("ada@skive.example", "Ada Bue")

		assertEquals("Ada Bue", again.get(assertNotNull(created.location)).json()["organizer"].asString())
	}

	@Test
	fun `R30 an organizer Google sends no name for is shown by their email`() {
		val bo = Api(port)
		bo.login("bo@skive.example", name = null)
		val created = bo.post("/api/competitions", mapOf("name" to "Hostcupen", "date" to "2027-10-02"))

		assertEquals("bo@skive.example", created.json()["organizer"].asString())
		assertEquals("bo@skive.example", bo.get(assertNotNull(created.location)).json()["organizer"].asString())
	}

	@Test
	fun `R33 an account whose email changes keeps its competitions`() {
		val created = api.post("/api/competitions", mapOf("name" to "Hostcupen", "date" to "2027-10-02"))
		val changed = Api(port)
		changed.login("ada.pil@skive.example", "Ada Pil", sub = "sub-ada@skive.example")

		assertEquals(200, changed.get(assertNotNull(created.location)).status)
	}

	@Test
	fun `R33 another account with the same email doesn't see the competition`() {
		val created = api.post("/api/competitions", mapOf("name" to "Hostcupen", "date" to "2027-10-02"))
		val other = Api(port)
		other.login("ada@skive.example", "Ada Pil", sub = "sub-another-ada")

		assertEquals(404, other.get(assertNotNull(created.location)).status)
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

	@Test
	fun `R33 an organizer lists only their own competitions`() {
		val cato = Api(port)
		cato.login("ada@skive.example", "Cato Pil", sub = "sub-lists-own")
		val created = cato.post("/api/competitions", mapOf("name" to "Vinterstevnet", "date" to "2027-01-16"))
		api.post("/api/competitions", mapOf("name" to "Hostcupen", "date" to "2027-10-02"))

		val list = cato.get("/api/competitions")

		assertEquals(200, list.status)
		assertEquals(listOf(cato.get(assertNotNull(created.location)).json()), list.json().toList())
	}

	@Test
	fun `R33 an account with no competitions gets an empty list`() {
		val cato = Api(port)
		cato.login("ada@skive.example", "Cato Pil", sub = "sub-lists-none")

		val list = cato.get("/api/competitions")

		assertEquals(200, list.status)
		assertEquals("[]", list.body)
	}

	@Test
	fun `R33 competitions are listed newest date first, then by name in Norwegian order`() {
		val cato = Api(port)
		cato.login("ada@skive.example", "Cato Pil", sub = "sub-lists-in-order")
		listOf(
			"Årsstevnet" to "2027-01-16",
			"vinterstevnet" to "2027-01-16",
			"Østcupen" to "2027-01-16",
			"Adventstevnet" to "2026-12-05",
			"Ærescupen" to "2027-01-16",
			"Klubbstevnet" to "2027-01-16",
			"Zoocupen" to "2027-01-16",
			"Hostcupen" to "2027-10-02",
		).forEach { (name, date) ->
			assertEquals(201, cato.post("/api/competitions", mapOf("name" to name, "date" to date)).status)
		}

		assertEquals(
			listOf(
				"Hostcupen",
				"Klubbstevnet",
				"vinterstevnet",
				"Zoocupen",
				"Ærescupen",
				"Østcupen",
				"Årsstevnet",
				"Adventstevnet",
			),
			cato.get("/api/competitions").json().toList().map { it["name"].asString() },
		)
	}
}
