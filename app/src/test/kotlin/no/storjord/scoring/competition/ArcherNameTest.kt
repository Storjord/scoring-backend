package no.storjord.scoring.competition

import no.storjord.scoring.PostgresContainer
import no.storjord.scoring.acceptance.Api
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.context.annotation.Import
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

@SpringBootTest(webEnvironment = RANDOM_PORT)
@Import(PostgresContainer::class)
class ArcherNameTest(
	@LocalServerPort private val port: Int,
	@Value("\${organizer.username}") private val username: String,
	@Value("\${organizer.password}") private val password: String,
) {

	private lateinit var api: Api
	private lateinit var archers: String

	@BeforeEach
	fun logInAndCreateCompetition() {
		api = Api(port)
		assertEquals(204, api.login(username, password).status)
		val created = api.post("/api/competitions", mapOf("name" to "Vinterstevnet", "date" to "2027-01-16"))
		archers = assertNotNull(created.location) + "/archers"
	}

	private fun register(name: String, membershipNumber: String) =
		api.post(archers, mapOf("name" to name, "bowType" to "recurve", "membershipNumber" to membershipNumber)).status

	@Test
	fun `R28 archers are listed in Norwegian alphabetical order, ignoring case`() {
		val names = listOf(
			"Åse Nilsen", "Zeno Bakke", "Øyvind Berg", "berit fjærsen", "Ævar Lund", "Olav Myr", "Anne Siktestokk",
		)
		names.forEachIndexed { i, name -> assertEquals(201, register(name, "810$i")) }

		val listed = api.get(archers).json().values().map { it["name"].asString() }

		assertEquals(
			listOf("Anne Siktestokk", "berit fjærsen", "Olav Myr", "Zeno Bakke", "Ævar Lund", "Øyvind Berg", "Åse Nilsen"),
			listed,
		)
	}

	@Test
	fun `R28 a name with a control character is refused, not taken for a duplicate`() {
		// PostgreSQL can't store a zero byte, and that error must not read as a taken number.
		assertEquals(400, register("Kari\u0000", "4711"))
		assertEquals(400, register("Kari\nPilestrand", "4712"))
		assertEquals(400, register("Kari\tPilestrand", "4713"))
	}
}
