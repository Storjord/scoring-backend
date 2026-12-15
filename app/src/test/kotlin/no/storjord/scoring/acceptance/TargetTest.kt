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
class TargetTest(
	@LocalServerPort private val port: Int,
	@Value("\${organizer.username}") private val username: String,
	@Value("\${organizer.password}") private val password: String,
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

	/** Registers an archer that must be accepted, and gives their id. */
	private fun archer(membershipNumber: String, bowType: String = "recurve", path: String = archers): String {
		val body = mapOf("name" to "Skytter $membershipNumber", "bowType" to bowType, "membershipNumber" to membershipNumber)
		val created = api.post(path, body)
		assertEquals(201, created.status)
		return created.json()["id"].asString()
	}

	private fun count(count: Any?, path: String = targets) = api.send("PUT", path, mapOf("count" to count))

	private fun assign(archerId: String, target: Any?, position: Any?, path: String = archers) =
		api.send("PUT", "$path/$archerId/assignment", mapOf("target" to target, "position" to position))

	/** Assigns an archer, which must be accepted. */
	private fun assigned(archerId: String, target: Int, position: String) =
		assertEquals(200, assign(archerId, target, position).status)

	private fun unassign(archerId: String, path: String = archers) = api.send("DELETE", "$path/$archerId/assignment")

	private fun host(hosted: Int, host: Any?, path: String = targets) =
		api.send("PUT", "$path/$hosted/host-target", mapOf("target" to host))

	private fun unhost(hosted: Int, path: String = targets) = api.send("DELETE", "$path/$hosted/host-target")

	/**
	 * The targets as lines such as `2: A1001 B1002` or `3: C1003 hosted by 2`:
	 * the number, each archer's position and membership number, and the host target.
	 */
	private fun layout(path: String = targets): List<String> {
		val response = api.get(path)
		assertEquals(200, response.status)
		return response.json().values().map { target ->
			val number = target["number"].asInt()
			val line = target["archers"].values().map { archer ->
				assertEquals(number, archer["assignment"]["target"].asInt(), "an archer on a target is assigned to it")
				archer["assignment"]["position"].asString() + archer["membershipNumber"].asString()
			}
			val host = target["hostTarget"]
			"$number:" + line.joinToString("") { " $it" } + if (host.isNull) "" else " hosted by ${host.asInt()}"
		}
	}

	// R29: the number of targets

	@Test
	fun `R29 a new competition has no targets`() {
		assertEquals(emptyList(), layout())
	}

	@Test
	fun `R29 the organizer sets the number of targets, numbered 1 to n`() {
		assertEquals(204, count(3).status)

		assertEquals(listOf("1:", "2:", "3:"), layout())
	}

	@Test
	fun `R29 the number of targets can be raised and lowered during setup`() {
		count(5)
		assertEquals(204, count(2).status)
		assertEquals(listOf("1:", "2:"), layout())

		assertEquals(204, count(4).status)
		assertEquals(listOf("1:", "2:", "3:", "4:"), layout())

		assertEquals(204, count(0).status)
		assertEquals(emptyList(), layout())
	}

	@Test
	fun `R29 the number of targets is 0 to 50`() {
		val invalid = listOf<Any?>(-1, 51, null)

		val statuses = invalid.map { count(it).status }

		assertEquals(List(invalid.size) { 400 }, statuses)
		assertEquals(400, api.send("PUT", targets, emptyMap<String, Any>()).status)
		assertEquals(emptyList(), layout())
		assertEquals(204, count(50).status)
		assertEquals(50, layout().size)
	}

	@Test
	fun `R29 a target with archers can't be removed`() {
		count(3)
		assigned(archer("1001"), 3, "A")

		assertEquals(409, count(2).status)
		assertEquals(listOf("1:", "2:", "3: A1001"), layout())
	}

	@Test
	fun `R29 empty targets above the last target with archers can be removed`() {
		count(4)
		assigned(archer("1001"), 2, "A")

		assertEquals(204, count(2).status)
		assertEquals(listOf("1:", "2: A1001"), layout())
	}

	// R25: assignments

	@Test
	fun `R25 the organizer assigns an archer to a target and a position`() {
		count(3)
		val kari = archer("1001")

		val response = assign(kari, 2, "B")

		assertEquals(200, response.status)
		val archer = response.json()
		assertEquals(kari, archer["id"].asString())
		assertEquals(2, archer["assignment"]["target"].asInt())
		assertEquals("B", archer["assignment"]["position"].asString())
		assertEquals(listOf(archer), api.get(archers).json().values().toList())
		assertEquals(listOf("1:", "2: B1001", "3:"), layout())
	}

	@Test
	fun `R25 archers on a target are listed by position`() {
		count(1)
		assigned(archer("1001"), 1, "D")
		assigned(archer("1002"), 1, "A")
		assigned(archer("1003"), 1, "C")

		assertEquals(listOf("1: A1002 C1003 D1001"), layout())
	}

	@Test
	fun `R25 the position is A to D, in uppercase`() {
		count(1)
		val kari = archer("1001")
		val invalid = listOf<Any?>("a", "E", "", "AB", " A", 1, null)

		val statuses = invalid.map { assign(kari, 1, it).status }

		assertEquals(List(invalid.size) { 400 }, statuses)
		assertEquals(400, api.send("PUT", "$archers/$kari/assignment", mapOf("position" to "A")).status)
		assertEquals(400, api.send("PUT", "$archers/$kari/assignment", mapOf("target" to 1)).status)
		assertEquals(listOf("1:"), layout())
		listOf("A", "B", "C", "D").forEach { assertEquals(200, assign(archer("200${it[0] - 'A'}"), 1, it).status) }
	}

	@Test
	fun `R25 each position holds one archer`() {
		count(1)
		assigned(archer("1001"), 1, "A")

		assertEquals(409, assign(archer("1002"), 1, "A").status)
		assertEquals(listOf("1: A1001"), layout())
	}

	@Test
	fun `R25 an archer is assigned only to a target from 1 to n`() {
		val kari = archer("1001")
		assertEquals(409, assign(kari, 1, "A").status)

		count(3)
		val statuses = listOf(0, -1, 4).map { assign(kari, it, "A").status }

		assertEquals(listOf(400, 400, 409), statuses, "below 1 is never a target, above n is not one yet")
		assertEquals(listOf("1:", "2:", "3:"), layout())
	}

	@Test
	fun `R25 the organizer moves an archer to another target or position`() {
		count(2)
		val kari = archer("1001")
		assigned(kari, 1, "A")

		assigned(kari, 1, "C")
		assertEquals(listOf("1: C1001", "2:"), layout())

		assigned(kari, 2, "B")
		assertEquals(listOf("1:", "2: B1001"), layout())
	}

	@Test
	fun `R25 assigning an archer to the position they hold changes nothing`() {
		count(1)
		val kari = archer("1001")
		assigned(kari, 1, "A")

		val again = assign(kari, 1, "A")

		assertEquals(200, again.status)
		assertEquals("A", again.json()["assignment"]["position"].asString())
		assertEquals(listOf("1: A1001"), layout())
	}

	@Test
	fun `R25 the organizer removes an archer's assignment`() {
		count(1)
		val kari = archer("1001")
		assigned(kari, 1, "A")

		assertEquals(204, unassign(kari).status)

		assertTrue(api.get(archers).json().values().single()["assignment"].isNull)
		assertEquals(listOf("1:"), layout())
		assertEquals(404, unassign(kari).status, "the archer has no assignment to remove")
	}

	@Test
	fun `R31 deleting an assigned archer frees their position`() {
		count(1)
		val kari = archer("1001")
		assigned(kari, 1, "A")

		assertEquals(204, api.send("DELETE", "$archers/$kari").status)

		assertEquals(listOf("1:"), layout())
		assigned(archer("1002"), 1, "A")
	}

	@Test
	fun `R25 an archer is assigned only through their own competition`() {
		count(1)
		val otherCompetition = newCompetition()
		val otherArchers = "$otherCompetition/archers"
		count(1, "$otherCompetition/targets")
		val theirs = archer("1001", path = otherArchers)

		assertEquals(404, assign(theirs, 1, "A").status)
		assertEquals(404, unassign(theirs).status)
		assertEquals(404, assign(UUID.randomUUID().toString(), 1, "A").status)
		assertEquals(404, unassign(UUID.randomUUID().toString()).status)
		assertEquals(listOf("1:"), layout())
		assertEquals(listOf("1:"), layout("$otherCompetition/targets"))
	}

	// R34: one bow type on a target

	@Test
	fun `R34 an archer of another bow type is refused on a target`() {
		count(2)
		assigned(archer("1001", "recurve"), 1, "A")
		val compound = archer("1002", "compound")

		assertEquals(409, assign(compound, 1, "B").status)
		assertEquals(listOf("1: A1001", "2:"), layout())
		assigned(compound, 2, "A")
	}

	@Test
	fun `R34 an archer alone on a target can move within it`() {
		count(1)
		val compound = archer("1001", "compound")
		assigned(compound, 1, "A")

		assigned(compound, 1, "B")

		assertEquals(listOf("1: B1001"), layout())
	}

	// R25: host targets

	@Test
	fun `R25 a target with a single archer is given a neighbouring host target`() {
		count(3)
		assigned(archer("1001"), 1, "A")
		assigned(archer("1002"), 2, "A")
		assigned(archer("1003"), 3, "A")

		assertEquals(204, host(2, 1).status)
		assertEquals(listOf("1: A1001", "2: A1002 hosted by 1", "3: A1003"), layout())
	}

	@Test
	fun `R25 the host target can be the one numbered above`() {
		count(2)
		assigned(archer("1001"), 1, "A")
		assigned(archer("1002"), 2, "A")

		assertEquals(204, host(1, 2).status)
		assertEquals(listOf("1: A1001 hosted by 2", "2: A1002"), layout())
	}

	@Test
	fun `R25 a host target that isn't a neighbour is refused`() {
		count(4)
		assigned(archer("1001"), 1, "A")
		assigned(archer("1003"), 3, "A")
		assigned(archer("1004"), 4, "A")

		assertEquals(409, host(1, 3).status)
		assertEquals(409, host(1, 4).status)
		assertEquals(409, host(1, 1).status)
		assertEquals(listOf("1: A1001", "2:", "3: A1003", "4: A1004"), layout())
	}

	@Test
	fun `R25 only a target with exactly one archer is hosted`() {
		count(3)
		assigned(archer("1001"), 1, "A")
		assigned(archer("1002"), 1, "B")
		assigned(archer("1003"), 2, "A")

		assertEquals(409, host(1, 2).status)
		assertEquals(409, host(3, 2).status)
		assertEquals(listOf("1: A1001 B1002", "2: A1003", "3:"), layout())
	}

	@Test
	fun `R25 a host target has at least one archer`() {
		count(2)
		assigned(archer("1001"), 1, "A")

		assertEquals(409, host(1, 2).status)
		assertEquals(listOf("1: A1001", "2:"), layout())
	}

	@Test
	fun `R25 a target hosts at most one other target`() {
		count(3)
		assigned(archer("1001"), 1, "A")
		assigned(archer("1002"), 2, "A")
		assigned(archer("1003"), 3, "A")
		assertEquals(204, host(1, 2).status)

		assertEquals(409, host(3, 2).status)
		assertEquals(listOf("1: A1001 hosted by 2", "2: A1002", "3: A1003"), layout())
	}

	@Test
	fun `R25 a hosted target can't host`() {
		count(3)
		assigned(archer("1001"), 1, "A")
		assigned(archer("1002"), 2, "A")
		assigned(archer("1003"), 3, "A")
		assertEquals(204, host(2, 1).status)

		assertEquals(409, host(3, 2).status)
		assertEquals(listOf("1: A1001", "2: A1002 hosted by 1", "3: A1003"), layout())
	}

	@Test
	fun `R25 a host target can't be hosted`() {
		count(3)
		assigned(archer("1001"), 1, "A")
		assigned(archer("1002"), 2, "A")
		assigned(archer("1003"), 3, "A")
		assertEquals(204, host(1, 2).status)

		assertEquals(409, host(2, 3).status)
		assertEquals(listOf("1: A1001 hosted by 2", "2: A1002", "3: A1003"), layout())
	}

	@Test
	fun `R25 a host target outside 1 to n is refused`() {
		count(2)
		assigned(archer("1001"), 1, "A")
		assigned(archer("1002"), 2, "A")

		assertEquals(400, host(1, 0).status)
		assertEquals(400, host(1, -1).status)
		assertEquals(409, host(2, 3).status)
		assertEquals(400, host(1, null).status)
		assertEquals(400, api.send("PUT", "$targets/1/host-target", emptyMap<String, Any>()).status)
		assertEquals(listOf("1: A1001", "2: A1002"), layout())
	}

	@Test
	fun `R25 a target outside 1 to n is not found`() {
		count(2)
		assigned(archer("1001"), 2, "A")

		assertEquals(404, host(3, 2).status)
		assertEquals(404, unhost(3).status)
		assertEquals(404, host(0, 1).status)
		assertEquals(404, unhost(0).status)
	}

	@Test
	fun `R25 the organizer replaces a host target`() {
		count(3)
		assigned(archer("1001"), 1, "A")
		assigned(archer("1002"), 2, "A")
		assigned(archer("1003"), 3, "A")
		host(2, 1)

		assertEquals(204, host(2, 3).status)
		assertEquals(listOf("1: A1001", "2: A1002 hosted by 3", "3: A1003"), layout())
	}

	@Test
	fun `R25 a host target can be set again to the same target`() {
		count(2)
		assigned(archer("1001"), 1, "A")
		assigned(archer("1002"), 2, "A")
		host(2, 1)

		assertEquals(204, host(2, 1).status)
		assertEquals(listOf("1: A1001", "2: A1002 hosted by 1"), layout())
	}

	@Test
	fun `R25 the organizer removes a host target`() {
		count(2)
		assigned(archer("1001"), 1, "A")
		assigned(archer("1002"), 2, "A")
		host(2, 1)

		assertEquals(204, unhost(2).status)
		assertEquals(listOf("1: A1001", "2: A1002"), layout())
		assertEquals(404, unhost(2).status, "the target has no host target to remove")
	}

	@Test
	fun `R25 the host target is removed when the hosted target gets a second archer`() {
		count(2)
		assigned(archer("1001"), 1, "A")
		assigned(archer("1002"), 2, "A")
		host(2, 1)

		assigned(archer("1003"), 2, "B")

		assertEquals(listOf("1: A1001", "2: A1002 B1003"), layout())
	}

	@Test
	fun `R25 the host target is removed when the hosted target's archer moves away`() {
		count(3)
		assigned(archer("1001"), 1, "A")
		val single = archer("1002")
		assigned(single, 2, "A")
		host(2, 1)

		assigned(single, 3, "A")

		assertEquals(listOf("1: A1001", "2:", "3: A1002"), layout())
	}

	@Test
	fun `R25 the host target is removed when the hosted target's archer is unassigned`() {
		count(2)
		assigned(archer("1001"), 1, "A")
		val single = archer("1002")
		assigned(single, 2, "A")
		host(2, 1)

		unassign(single)
		assigned(single, 2, "A")

		assertEquals(listOf("1: A1001", "2: A1002"), layout())
	}

	@Test
	fun `R25 the host target is removed when the hosted target's archer is deleted`() {
		count(2)
		assigned(archer("1001"), 1, "A")
		val single = archer("1002")
		assigned(single, 2, "A")
		host(2, 1)

		assertEquals(204, api.send("DELETE", "$archers/$single").status)
		assigned(archer("1003"), 2, "A")

		assertEquals(listOf("1: A1001", "2: A1003"), layout())
	}

	@Test
	fun `R25 the host target is removed when the host has no archers left`() {
		count(3)
		val hostArcher = archer("1001")
		assigned(hostArcher, 1, "A")
		assigned(archer("1002"), 2, "A")
		host(2, 1)

		assigned(hostArcher, 3, "A")

		assertEquals(listOf("1:", "2: A1002", "3: A1001"), layout())
	}

	@Test
	fun `R25 the host target is removed when the host's archer moves onto the hosted target`() {
		count(2)
		val hostArcher = archer("1001")
		assigned(hostArcher, 1, "A")
		assigned(archer("1002"), 2, "A")
		host(2, 1)

		assigned(hostArcher, 2, "B")

		assertEquals(listOf("1:", "2: A1002 B1001"), layout())
	}

	@Test
	fun `R25 the host target stays while the hosted target has one archer and the host has archers`() {
		count(2)
		val hostArcher = archer("1001")
		assigned(hostArcher, 1, "A")
		val single = archer("1002")
		assigned(single, 2, "A")
		host(2, 1)

		assigned(archer("1003"), 1, "B")
		assigned(hostArcher, 1, "C")
		assigned(single, 2, "D")

		assertEquals(listOf("1: B1003 C1001", "2: D1002 hosted by 1"), layout())
	}

	// R34: host targets and bow types

	@Test
	fun `R34 a host target has the same bow type as the archer it hosts`() {
		count(2)
		assigned(archer("1001", "compound"), 1, "A")
		assigned(archer("1002", "recurve"), 2, "A")

		assertEquals(409, host(2, 1).status)
		assertEquals(listOf("1: A1001", "2: A1002"), layout())
	}

	@Test
	fun `R34 an archer of another bow type is refused on a host target, which stays`() {
		count(2)
		assigned(archer("1001", "recurve"), 1, "A")
		assigned(archer("1002", "recurve"), 2, "A")
		host(2, 1)

		assertEquals(409, assign(archer("1003", "compound"), 1, "B").status)
		assertEquals(listOf("1: A1001", "2: A1002 hosted by 1"), layout())
	}

	@Test
	fun `R34 a former host target with no archers takes any bow type`() {
		count(2)
		val hostArcher = archer("1001", "recurve")
		assigned(hostArcher, 1, "A")
		assigned(archer("1002", "recurve"), 2, "A")
		host(2, 1)
		unassign(hostArcher)

		assigned(archer("1003", "compound"), 1, "A")

		assertEquals(listOf("1: A1003", "2: A1002"), layout(), "the host target went when its last archer did")
	}

	// R33: a competition that doesn't exist

	@Test
	fun `R33 the targets of a competition that doesn't exist are not found`() {
		val missing = "/api/competitions/${UUID.randomUUID()}"
		val archerId = UUID.randomUUID().toString()

		assertEquals(404, count(1, "$missing/targets").status)
		assertEquals(404, api.get("$missing/targets").status)
		assertEquals(404, assign(archerId, 1, "A", "$missing/archers").status)
		assertEquals(404, unassign(archerId, "$missing/archers").status)
		assertEquals(404, host(1, 2, "$missing/targets").status)
		assertEquals(404, unhost(1, "$missing/targets").status)
	}
}
