package no.storjord.scoring.competition

import no.storjord.scoring.PostgresContainer
import no.storjord.scoring.acceptance.Api
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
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
class ArcherAccessTest(
	@LocalServerPort private val port: Int,
	@Value("\${organizer.username}") private val username: String,
	@Value("\${organizer.password}") private val password: String,
	@Autowired private val competitions: CompetitionRepository,
) {

	private lateinit var api: Api

	@BeforeEach
	fun logIn() {
		api = Api(port)
		assertEquals(204, api.login(username, password).status)
	}

	private fun handOver(competition: CompetitionEntity, organizer: String) =
		competitions.save(CompetitionEntity(competition.id, competition.name, competition.date, organizer))

	@Test
	fun `R33 the archers of a competition another organizer created are not found`() {
		// Only one account can log in until #27, so the competition is created
		// with archers through the API and then handed to another organizer.
		val created = api.post("/api/competitions", mapOf("name" to "Klubbmesterskapet", "date" to "2027-03-06"))
		val archers = assertNotNull(created.location) + "/archers"
		val archer = mapOf("name" to "Kari Pilestrand", "bowType" to "recurve", "membershipNumber" to "4711")
		val registered = api.post(archers, archer)
		assertEquals(201, registered.status)
		val archerId = registered.json()["id"].asString()
		val competition = competitions.findById(UUID.fromString(created.json()["id"].asString())).orElseThrow()
		handOver(competition, "other-organizer")

		val other = mapOf("name" to "Per Fjærsen", "bowType" to "compound", "membershipNumber" to "4712")
		assertEquals(404, api.post(archers, other).status)
		assertEquals(404, api.get(archers).status)
		assertEquals(404, api.send("DELETE", "$archers/$archerId").status)

		handOver(competition, username)
		val listed = api.get(archers).json().values().map { it["membershipNumber"].asString() }
		assertEquals(listOf("4711"), listed)
	}
}
