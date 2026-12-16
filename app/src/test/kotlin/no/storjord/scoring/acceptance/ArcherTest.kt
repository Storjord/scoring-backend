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
import kotlin.test.assertTrue

@SpringBootTest(webEnvironment = RANDOM_PORT)
@Import(PostgresContainer::class)
class ArcherTest(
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
		archers = newCompetition() + "/archers"
	}

	private fun newCompetition(): String {
		val created = api.post("/api/competitions", mapOf("name" to "Vinterstevnet", "date" to "2027-01-16"))
		assertEquals(201, created.status)
		return assertNotNull(created.location)
	}

	private fun archer(name: String = "Kari Pilestrand", bowType: String = "recurve", membershipNumber: Any? = "4711") =
		mapOf("name" to name, "bowType" to bowType, "membershipNumber" to membershipNumber)

	private fun register(path: String = archers, body: Map<String, Any?> = archer()) = api.post(path, body)

	/** Registers an archer that must be accepted, and gives their id. */
	private fun registered(path: String = archers, body: Map<String, Any?> = archer()): String {
		val created = register(path, body)
		assertEquals(201, created.status)
		return created.json()["id"].asString()
	}

	private fun listed(path: String = archers): List<Pair<String, String>> {
		val list = api.get(path)
		assertEquals(200, list.status)
		return list.json().values().map { it["name"].asString() to it["membershipNumber"].asString() }
	}

	private fun delete(path: String) = api.send("DELETE", path)

	// R28: registering

	@Test
	fun `R28 the organizer registers an archer by name, bow type and membership number`() {
		val created = register(body = archer("Kari Pilestrand", "compound", "4711"))

		assertEquals(201, created.status)
		val archer = created.json()
		UUID.fromString(archer["id"].asString())
		assertEquals("Kari Pilestrand", archer["name"].asString())
		assertEquals("compound", archer["bowType"].asString())
		assertEquals("4711", archer["membershipNumber"].asString())
		assertTrue(archer["assignment"].isNull, "a new archer has no assignment")
		assertEquals(listOf(archer), api.get(archers).json().values().toList())
	}

	@Test
	fun `R28 both bow types can be registered`() {
		assertEquals(201, register(body = archer(bowType = "recurve", membershipNumber = "1001")).status)
		assertEquals(201, register(body = archer(bowType = "compound", membershipNumber = "1002")).status)
	}

	@Test
	fun `R28 a membership number can start with 0`() {
		val created = register(body = archer(membershipNumber = "0042"))

		assertEquals(201, created.status)
		assertEquals("0042", created.json()["membershipNumber"].asString())
		assertEquals(listOf("Kari Pilestrand" to "0042"), listed())
	}

	@Test
	fun `R28 names can repeat`() {
		assertEquals(201, register(body = archer("Ola Buestreng", membershipNumber = "2001")).status)
		assertEquals(201, register(body = archer("Ola Buestreng", membershipNumber = "2002")).status)

		assertEquals(listOf("Ola Buestreng" to "2001", "Ola Buestreng" to "2002"), listed())
	}

	@Test
	fun `R28 a membership number is registered only once in a competition`() {
		assertEquals(201, register(body = archer("Kari Pilestrand", "recurve", "4711")).status)

		val again = register(body = archer("Per Fjærsen", "compound", "4711"))

		assertEquals(409, again.status)
		assertEquals(listOf("Kari Pilestrand" to "4711"), listed())
	}

	@Test
	fun `R28 the same membership number can be registered in another competition`() {
		val otherArchers = newCompetition() + "/archers"
		assertEquals(201, register(body = archer(membershipNumber = "4711")).status)

		assertEquals(201, register(otherArchers, archer(membershipNumber = "4711")).status)
	}

	@Test
	fun `R28 a membership number is a string of exactly 4 digits, never trimmed`() {
		val invalid = listOf<Any?>(
			"471", "47110", "", "47a1", "47-1", " 4711", "4711 ", "４７１１",
			4711, null,
		)

		val statuses = invalid.map { register(body = archer(membershipNumber = it)).status }

		assertEquals(List(invalid.size) { 400 }, statuses)
		assertEquals(400, register(body = mapOf("name" to "Kari Pilestrand", "bowType" to "recurve")).status)
		assertEquals(emptyList(), listed())
	}

	@Test
	fun `R28 an archer's name is not blank and at most 100 characters`() {
		assertEquals(400, register(body = archer(name = "", membershipNumber = "3001")).status)
		assertEquals(400, register(body = archer(name = "   ", membershipNumber = "3002")).status)
		assertEquals(400, register(body = mapOf("bowType" to "recurve", "membershipNumber" to "3003")).status)
		assertEquals(400, register(body = archer(name = "x".repeat(101), membershipNumber = "3004")).status)
		assertEquals(201, register(body = archer(name = "x".repeat(100), membershipNumber = "3005")).status)
	}

	@Test
	fun `R28 the bow type is recurve or compound, in lowercase`() {
		val invalid = listOf("Recurve", "COMPOUND", "barebow", "", " recurve")

		val statuses = invalid.map { register(body = archer(bowType = it)).status }

		assertEquals(List(invalid.size) { 400 }, statuses)
		assertEquals(400, register(body = mapOf("name" to "Kari Pilestrand", "membershipNumber" to "4711")).status)
		assertEquals(emptyList(), listed())
	}

	// R28: listing

	@Test
	fun `R28 archers are listed by name, then membership number`() {
		register(body = archer("Ola Buestreng", membershipNumber = "5003"))
		register(body = archer("Anne Siktestokk", membershipNumber = "5009"))
		register(body = archer("Ola Buestreng", membershipNumber = "5001"))
		register(body = archer("Berit Fjærsen", membershipNumber = "5002"))

		assertEquals(
			listOf(
				"Anne Siktestokk" to "5009",
				"Berit Fjærsen" to "5002",
				"Ola Buestreng" to "5001",
				"Ola Buestreng" to "5003",
			),
			listed(),
		)
	}

	@Test
	fun `R28 archers are listed in Norwegian order, ignoring case, then membership number`() {
		register(body = archer("Åse Fjærsen", membershipNumber = "7006"))
		register(body = archer("anna Pil", membershipNumber = "7002"))
		register(body = archer("Øystein Pil", membershipNumber = "7005"))
		register(body = archer("Anna Pil", membershipNumber = "7001"))
		register(body = archer("Æsa Pil", membershipNumber = "7004"))
		register(body = archer("Zara Pil", membershipNumber = "7003"))

		assertEquals(
			listOf(
				"Anna Pil" to "7001",
				"anna Pil" to "7002",
				"Zara Pil" to "7003",
				"Æsa Pil" to "7004",
				"Øystein Pil" to "7005",
				"Åse Fjærsen" to "7006",
			),
			listed(),
		)
	}

	@Test
	fun `R28 archers are listed word by word, so a space or hyphen comes before any letter`() {
		register(body = archer("Annabel Fjær", membershipNumber = "8001"))
		register(body = archer("Anna Pil", membershipNumber = "8002"))
		register(body = archer("Anna-Lise Bu", membershipNumber = "8003"))

		assertEquals(
			listOf("Anna Pil" to "8002", "Anna-Lise Bu" to "8003", "Annabel Fjær" to "8001"),
			listed(),
		)
	}

	@Test
	fun `R28 a competition lists only its own archers`() {
		val otherArchers = newCompetition() + "/archers"
		register(body = archer("Kari Pilestrand", membershipNumber = "6001"))
		register(otherArchers, archer("Per Fjærsen", membershipNumber = "6002"))

		assertEquals(listOf("Kari Pilestrand" to "6001"), listed())
		assertEquals(listOf("Per Fjærsen" to "6002"), listed(otherArchers))
	}

	// R31: deleting

	@Test
	fun `R31 the organizer deletes an archer registered by mistake`() {
		register(body = archer("Kari Pilestrand", membershipNumber = "7001"))
		val mistake = registered(body = archer("Per Fjærsen", membershipNumber = "7002"))

		assertEquals(204, delete("$archers/$mistake").status)

		assertEquals(listOf("Kari Pilestrand" to "7001"), listed())
	}

	@Test
	fun `R31 a deleted archer's membership number can be registered again`() {
		val mistake = registered(body = archer("Per Fjærsen", membershipNumber = "7003"))
		delete("$archers/$mistake")

		assertEquals(201, register(body = archer("Kari Pilestrand", membershipNumber = "7003")).status)
	}

	@Test
	fun `R31 deleting an archer that doesn't exist is not found`() {
		val deleted = registered(body = archer(membershipNumber = "7004"))
		delete("$archers/$deleted")

		assertEquals(404, delete("$archers/$deleted").status)
		assertEquals(404, delete("$archers/${UUID.randomUUID()}").status)
	}

	@Test
	fun `R31 an archer is deleted only through their own competition`() {
		val otherArchers = newCompetition() + "/archers"
		val theirs = registered(otherArchers, archer("Per Fjærsen", membershipNumber = "7005"))

		assertEquals(404, delete("$archers/$theirs").status)
		assertEquals(listOf("Per Fjærsen" to "7005"), listed(otherArchers))
	}

	// R33: a competition that doesn't exist

	@Test
	fun `R33 the archers of a competition that doesn't exist are not found`() {
		val missing = "/api/competitions/${UUID.randomUUID()}/archers"

		assertEquals(404, register(missing).status)
		assertEquals(404, api.get(missing).status)
		assertEquals(404, delete("$missing/${UUID.randomUUID()}").status)
	}
}
