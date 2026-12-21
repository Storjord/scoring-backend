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
class ArcherAccessTest(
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
	fun `R33 the archers of a competition another organizer created are not found`() {
		val created = api.post("/api/competitions", mapOf("name" to "Klubbmesterskapet", "date" to "2027-03-06"))
		val archers = assertNotNull(created.location) + "/archers"
		val archer = mapOf("name" to "Kari Pilestrand", "bowType" to "recurve", "membershipNumber" to "4711")
		val registered = api.post(archers, archer)
		assertEquals(201, registered.status)
		val archerId = registered.json()["id"].asString()
		val bo = Api(port)
		bo.login("bo@skive.example")

		val other = mapOf("name" to "Per Fjærsen", "bowType" to "compound", "membershipNumber" to "4712")
		assertEquals(404, bo.post(archers, other).status)
		assertEquals(404, bo.get(archers).status)
		assertEquals(404, bo.send("DELETE", "$archers/$archerId").status)

		val listed = api.get(archers).json().values().map { it["membershipNumber"].asString() }
		assertEquals(listOf("4711"), listed)
	}
}
