package no.storjord.scoring.competition

import no.storjord.scoring.MockLoginServer
import no.storjord.scoring.PostgresContainer
import no.storjord.scoring.acceptance.Api
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.context.annotation.Import
import java.time.LocalDate
import java.util.UUID
import kotlin.test.assertEquals

@SpringBootTest(webEnvironment = RANDOM_PORT)
@Import(PostgresContainer::class, MockLoginServer::class)
class CompetitionAccessTest(
	@LocalServerPort private val port: Int,
	@Autowired private val competitions: CompetitionRepository,
) {

	private lateinit var api: Api

	@BeforeEach
	fun logIn() {
		api = Api(port)
		api.login("ada@skive.example")
		assertEquals(200, api.get("/api/me").status)
	}

	@Test
	fun `R33 a competition another organizer created is not found`() {
		// Only one account can log in until #27, so the other organizer's
		// competition is stored directly.
		val date = LocalDate.of(2027, 3, 6)
		val theirs = CompetitionEntity(UUID.randomUUID(), "Klubbmesterskapet", date, "other-organizer")
		competitions.save(theirs)

		assertEquals(404, api.get("/api/competitions/${theirs.id}").status)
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
}
