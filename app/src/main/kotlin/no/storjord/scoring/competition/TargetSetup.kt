package no.storjord.scoring.competition

import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import java.util.UUID
import kotlin.math.abs

fun notFound() = ResponseStatusException(HttpStatus.NOT_FOUND)

fun conflict() = ResponseStatusException(HttpStatus.CONFLICT)

// Targets, assignments and host targets (R25, R29, R34). Every change first locks the
// competition, so two changes to one setup can't both pass the checks. Each method
// answers 404 for a competition that is another organizer's or doesn't exist (R33).
// A refusal throws, which rolls the whole change back.
@Service
@Transactional
class TargetSetup(
	private val competitions: CompetitionRepository,
	private val targets: TargetRepository,
	private val archers: ArcherRepository,
) {

	private fun lock(competitionId: UUID, organizerId: UUID) {
		if (competitions.findForUpdateByIdAndOrganizerId(competitionId, organizerId).isEmpty) throw notFound()
	}

	private fun archer(competitionId: UUID, archerId: UUID) =
		archers.findByIdAndCompetitionId(archerId, competitionId).orElseThrow(::notFound)

	/** The assigned archers of the competition, by target number, each target's by position. */
	private fun assigned(competitionId: UUID) =
		archers.findByCompetitionIdAndTargetNotNullOrderByPosition(competitionId).groupBy { it.target }

	// A host target lasts only while the hosted target has exactly one archer and the host has at least one (R25).
	private fun removeBrokenHostTargets(competitionId: UUID) {
		val assigned = assigned(competitionId)
		targets.findByCompetitionIdOrderByNumber(competitionId)
			.filter { it.hostTarget != null && (assigned[it.number]?.size != 1 || assigned[it.hostTarget] == null) }
			.forEach { it.hostedBy(null) }
	}

	// Targets are numbered 1 to n, and one with archers can't be removed (R29).
	fun count(competitionId: UUID, organizerId: UUID, count: Int) {
		lock(competitionId, organizerId)
		if (archers.existsByCompetitionIdAndTargetGreaterThan(competitionId, count)) throw conflict()
		val existing = targets.findByCompetitionIdOrderByNumber(competitionId)
		targets.deleteAll(existing.drop(count))
		targets.saveAll((existing.size + 1..count).map { TargetEntity(UUID.randomUUID(), competitionId, it) })
	}

	// One archer at each position, and one bow type on a target and its host target (R25, R34).
	fun assign(competitionId: UUID, organizerId: UUID, archerId: UUID, target: Int, position: String): Archer {
		lock(competitionId, organizerId)
		val archer = archer(competitionId, archerId)
		val count = targets.findByCompetitionIdOrderByNumber(competitionId).size
		val others = assigned(competitionId)[target].orEmpty().filter { it.id != archerId }
		// A host target's archers have the hosted archer's bow type, so checking the
		// target's own archers covers its host role too (R34).
		val allowed = target <= count && others.filter { it.position == position || it.bowType != archer.bowType }.isEmpty()
		if (!allowed) throw conflict()
		archer.target = target
		archer.position = position
		removeBrokenHostTargets(competitionId)
		return Archer(archer)
	}

	fun unassign(competitionId: UUID, organizerId: UUID, archerId: UUID) {
		lock(competitionId, organizerId)
		val archer = archer(competitionId, archerId)
		if (archer.target == null) throw notFound()
		archer.target = null
		archer.position = null
		removeBrokenHostTargets(competitionId)
	}

	// Deleting is allowed until the competition's first entry (R31). Entries come in #5.
	fun delete(competitionId: UUID, organizerId: UUID, archerId: UUID) {
		lock(competitionId, organizerId)
		archers.delete(archer(competitionId, archerId))
		removeBrokenHostTargets(competitionId)
	}

	// The host is a neighbour with archers of the hosted archer's bow type. A target hosts
	// at most one other, and a hosted target can't host (R25, R34).
	fun host(competitionId: UUID, organizerId: UUID, number: Int, host: Int) {
		lock(competitionId, organizerId)
		val all = targets.findByCompetitionIdOrderByNumber(competitionId)
		val hosted = all.getOrNull(number - 1) ?: throw notFound()
		val assigned = assigned(competitionId)
		val single = assigned[number]?.singleOrNull()
		val hostArchers = assigned[host].orEmpty()
		val allowed = single != null && abs(host - number) == 1 && hostArchers.isNotEmpty() &&
			all[host - 1].hostTarget == null &&
			all.filter { it.hostTarget == number || (it.hostTarget == host && it.number != number) }.isEmpty() &&
			hostArchers.filter { it.bowType != single.bowType }.isEmpty()
		if (!allowed) throw conflict()
		hosted.hostedBy(host)
	}

	fun unhost(competitionId: UUID, organizerId: UUID, number: Int) {
		lock(competitionId, organizerId)
		val hosted = targets.findByCompetitionIdOrderByNumber(competitionId).getOrNull(number - 1) ?: throw notFound()
		if (hosted.hostTarget == null) throw notFound()
		hosted.hostedBy(null)
	}
}
