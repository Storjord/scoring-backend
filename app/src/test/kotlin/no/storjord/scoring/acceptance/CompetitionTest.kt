package no.storjord.scoring.acceptance

import no.storjord.scoring.PostgresContainer
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.context.annotation.Import
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

@SpringBootTest(webEnvironment = RANDOM_PORT)
@Import(PostgresContainer::class)
class CompetitionTest(
	@LocalServerPort private val port: Int,
	@Value("\${organizer.username}") private val username: String,
	@Value("\${organizer.password}") private val password: String,
) {

	private lateinit var api: Api

	@BeforeEach
	fun logIn() {
		api = Api(port)
		assertEquals(204, api.login(username, password).status)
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

		assertEquals(username, created.json()["organizer"].asString())
		assertEquals(username, api.get(assertNotNull(created.location)).json()["organizer"].asString())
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
