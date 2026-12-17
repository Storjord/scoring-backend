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
class TargetAccessTest(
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

	private fun archer(archers: String, membershipNumber: String, target: Int): String {
		val body = mapOf(
			"name" to "Skytter $membershipNumber",
			"bowType" to "recurve",
			"membershipNumber" to membershipNumber,
		)
		val id = api.post(archers, body).json()["id"].asString()
		assertEquals(200, api.send("PUT", "$archers/$id/assignment", mapOf("target" to target, "position" to "A")).status)
		return id
	}

	@Test
	fun `R33 the targets of a competition another organizer created are not found`() {
		// Only one account can log in until #27, so the competition is set up
		// through the API and then handed to another organizer.
		val created = api.post("/api/competitions", mapOf("name" to "Klubbmesterskapet", "date" to "2027-03-06"))
		val path = assertNotNull(created.location)
		val archers = "$path/archers"
		val targets = "$path/targets"
		assertEquals(204, api.send("PUT", targets, mapOf("count" to 3)).status)
		archer(archers, "1001", 1)
		val single = archer(archers, "1002", 2)
		val alone = archer(archers, "1003", 3)
		assertEquals(204, api.send("PUT", "$targets/3/host-target", mapOf("target" to 2)).status)
		val codes = api.get(targets).json().values().map { it["targetCode"].toString() }
		val competition = competitions.findById(UUID.fromString(created.json()["id"].asString())).orElseThrow()
		handOver(competition, "other-organizer")

		val statuses = listOf(
			api.get(targets),
			api.send("PUT", targets, mapOf("count" to 4)),
			api.send("PUT", "$archers/$single/assignment", mapOf("target" to 2, "position" to "B")),
			api.send("DELETE", "$archers/$alone/assignment"),
			api.send("DELETE", "$archers/$single"),
			api.send("PUT", "$targets/2/host-target", mapOf("target" to 1)),
			api.send("DELETE", "$targets/3/host-target"),
			api.post("$targets/1/target-code"),
		).map { it.status }

		assertEquals(List(statuses.size) { 404 }, statuses)
		handOver(competition, username)
		assertEquals(codes, api.get(targets).json().values().map { it["targetCode"].toString() })
		val layout = api.get(targets).json().values().map { target ->
			target["archers"].values().map { it["assignment"]["position"].asString() } to target["hostTarget"].isNull
		}
		assertEquals(listOf(listOf("A") to true, listOf("A") to true, listOf("A") to false), layout)
	}
}
