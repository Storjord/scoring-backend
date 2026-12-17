package no.storjord.scoring.acceptance

import no.storjord.scoring.PostgresContainer
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.context.annotation.Import
import tools.jackson.databind.JsonNode
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

// 6 characters with no 0/O or 1/I/L (R5).
private val targetCode = Regex("[2-9A-HJKMNP-Z]{6}")

@SpringBootTest(webEnvironment = RANDOM_PORT)
@Import(PostgresContainer::class)
class TargetCodeTest(
	@LocalServerPort private val port: Int,
	@Value("\${organizer.username}") private val username: String,
	@Value("\${organizer.password}") private val password: String,
	@Value("\${frontend.url}") private val frontendUrl: String,
) {

	private lateinit var api: Api
	private lateinit var archers: String
	private lateinit var targets: String

	@BeforeEach
	fun logInAndCreateCompetition() {
		api = Api(port)
		assertEquals(204, api.login(username, password).status)
		val competition = newCompetition()
		archers = "$competition/archers"
		targets = "$competition/targets"
	}

	private fun newCompetition(): String {
		val created = api.post("/api/competitions", mapOf("name" to "Vinterstevnet", "date" to "2027-01-16"))
		assertEquals(201, created.status)
		return assertNotNull(created.location)
	}

	private fun count(count: Int, path: String = targets) =
		assertEquals(204, api.send("PUT", path, mapOf("count" to count)).status)

	/** Registers an archer and assigns them to position A of a target. */
	private fun archerOn(target: Int, membershipNumber: String): String {
		val body = mapOf(
			"name" to "Skytter $membershipNumber",
			"bowType" to "recurve",
			"membershipNumber" to membershipNumber,
		)
		val id = api.post(archers, body).json()["id"].asString()
		assertEquals(200, api.send("PUT", "$archers/$id/assignment", mapOf("target" to target, "position" to "A")).status)
		return id
	}

	private fun host(hosted: Int, host: Int) =
		assertEquals(204, api.send("PUT", "$targets/$hosted/host-target", mapOf("target" to host)).status)

	private fun newCode(number: Int, path: String = targets) = api.post("$path/$number/target-code")

	private fun list(path: String = targets): List<JsonNode> {
		val response = api.get(path)
		assertEquals(200, response.status)
		return response.json().values().toList()
	}

	/** Each target's code, or null for a hosted target. */
	private fun codes(path: String = targets) =
		list(path).map { target -> target["targetCode"].let { if (it.isNull) null else it.asString() } }

	@Test
	fun `R5 each target has a target code and a link that holds it`() {
		count(3)

		list().forEach { target ->
			val code = target["targetCode"].asString()
			assertTrue(targetCode.matches(code), code)
			assertEquals("$frontendUrl/join/$code", target["link"].asString())
		}
	}

	@Test
	fun `R5 a target code is 6 characters with no look-alikes`() {
		count(50)

		val codes = codes().filterNotNull()

		assertEquals(50, codes.size)
		assertEquals(emptyList(), codes.filterNot(targetCode::matches))
	}

	@Test
	fun `R5 target codes are unique among targets of competitions that aren't finished`() {
		count(50)
		val other = "${newCompetition()}/targets"
		count(50, other)

		val codes = codes() + codes(other)

		assertEquals(100, codes.filterNotNull().toSet().size)
	}

	@Test
	fun `R5 changing the number of targets keeps the codes of the targets that stay`() {
		count(2)
		val before = codes()

		count(4)
		val raised = codes()
		assertEquals(before, raised.take(2))
		assertEquals(4, raised.filterNotNull().toSet().size)

		count(1)
		assertEquals(before.take(1), codes())
	}

	@Test
	fun `R5 the organizer makes a new target code, which replaces the old one`() {
		count(2)
		val before = codes()

		val response = newCode(1)

		assertEquals(200, response.status)
		val target = response.json()
		assertEquals(1, target["number"].asInt())
		assertTrue(target["archers"].values().toList().isEmpty())
		assertTrue(target["hostTarget"].isNull)
		val code = target["targetCode"].asString()
		assertTrue(targetCode.matches(code), code)
		assertNotEquals(before[0], code)
		assertEquals("$frontendUrl/join/$code", target["link"].asString())
		assertEquals(listOf(code, before[1]), codes())
	}

	@Test
	fun `R5 a new target code for a target outside 1 to n is not found`() {
		count(2)
		val before = codes()

		assertEquals(404, newCode(0).status)
		assertEquals(404, newCode(3).status)
		assertEquals(before, codes())
	}

	@Test
	fun `R25 a hosted target has no target code or link`() {
		count(2)
		archerOn(1, "1001")
		archerOn(2, "1002")

		host(2, 1)

		val hosted = list()[1]
		assertTrue(hosted["targetCode"].isNull)
		assertTrue(hosted["link"].isNull)
		assertNotNull(codes()[0])
		assertEquals(409, newCode(2).status)
		assertNull(codes()[1])
	}

	@Test
	fun `R25 a target the organizer stops hosting gets a new target code`() {
		count(2)
		archerOn(1, "1001")
		archerOn(2, "1002")
		val before = codes()[1]
		host(2, 1)

		assertEquals(204, api.send("DELETE", "$targets/2/host-target").status)

		val after = assertNotNull(codes()[1])
		assertTrue(targetCode.matches(after), after)
		assertNotEquals(before, after)
	}

	@Test
	fun `R25 a target whose host target is removed by a change gets a new target code`() {
		count(2)
		archerOn(1, "1001")
		val single = archerOn(2, "1002")
		val before = codes()[1]
		host(2, 1)

		assertEquals(204, api.send("DELETE", "$archers/$single/assignment").status)

		val after = assertNotNull(codes()[1])
		assertTrue(targetCode.matches(after), after)
		assertNotEquals(before, after)
	}

	@Test
	fun `R33 a new target code for a competition that doesn't exist is not found`() {
		assertEquals(404, newCode(1, "/api/competitions/${UUID.randomUUID()}/targets").status)
	}
}
