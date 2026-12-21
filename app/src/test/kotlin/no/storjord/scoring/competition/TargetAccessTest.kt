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
import kotlin.test.assertNotNull

@SpringBootTest(webEnvironment = RANDOM_PORT)
@Import(PostgresContainer::class, MockLoginServer::class)
class TargetAccessTest(
	@LocalServerPort private val port: Int,
) {

	private lateinit var api: Api

	@BeforeEach
	fun logIn() {
		api = Api(port)
		api.login("ada@skive.example")
		assertEquals(200, api.get("/api/me").status)
	}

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
		val bo = Api(port)
		bo.login("bo@skive.example")

		val statuses = listOf(
			bo.get(targets),
			bo.send("PUT", targets, mapOf("count" to 4)),
			bo.send("PUT", "$archers/$single/assignment", mapOf("target" to 2, "position" to "B")),
			bo.send("DELETE", "$archers/$alone/assignment"),
			bo.send("DELETE", "$archers/$single"),
			bo.send("PUT", "$targets/2/host-target", mapOf("target" to 1)),
			bo.send("DELETE", "$targets/3/host-target"),
			bo.post("$targets/1/target-code"),
		).map { it.status }

		assertEquals(List(statuses.size) { 404 }, statuses)
		assertEquals(codes, api.get(targets).json().values().map { it["targetCode"].toString() })
		val layout = api.get(targets).json().values().map { target ->
			target["archers"].values().map { it["assignment"]["position"].asString() } to target["hostTarget"].isNull
		}
		assertEquals(listOf(listOf("A") to true, listOf("A") to true, listOf("A") to false), layout)
	}
}
