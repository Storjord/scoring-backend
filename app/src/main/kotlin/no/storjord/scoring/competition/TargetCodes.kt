package no.storjord.scoring.competition

import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

class Target(
	val number: Int,
	val archers: List<Archer>,
	val hostTarget: Int?,
	val targetCode: String?,
	val link: String?,
)

// The targets with their archers, target codes and links, and new codes on request (R5, R25).
// Each method answers 404 for a competition that is another organizer's or doesn't exist (R33).
@Service
@Transactional
class TargetCodes(
	private val competitions: CompetitionRepository,
	private val targets: TargetRepository,
	private val archers: ArcherRepository,
	@Value("\${frontend.url:}") private val frontendUrl: String,
) {

	init {
		check(frontendUrl.isNotBlank()) { "Set FRONTEND_URL to the frontend's address, which target links point to" }
	}

	/** The assigned archers of the competition, by target number, each target's by position. */
	private fun assigned(competitionId: UUID) =
		archers.findByCompetitionIdAndTargetNotNullOrderByPosition(competitionId).groupBy { it.target }

	// The link holds the target code, so a phone can join by scanning it (R5).
	private fun view(target: TargetEntity, archers: List<ArcherEntity>?) = Target(
		target.number,
		archers.orEmpty().map(::Archer),
		target.hostTarget,
		target.targetCode,
		target.targetCode?.let { "$frontendUrl/join/$it" },
	)

	@Transactional(readOnly = true)
	fun targets(competitionId: UUID, organizer: String): List<Target> {
		if (competitions.findByIdAndOrganizer(competitionId, organizer).isEmpty) throw notFound()
		val assigned = assigned(competitionId)
		return targets.findByCompetitionIdOrderByNumber(competitionId).map { view(it, assigned[it.number]) }
	}

	// A new code stops the old one working. A hosted target has none (R5, R25). Locking
	// the competition keeps a concurrent host target change from slipping in between.
	fun replace(competitionId: UUID, organizer: String, number: Int): Target {
		val locked = competitions.findForUpdateByIdAndOrganizer(competitionId, organizer).isPresent
		val target = targets.findByCompetitionIdOrderByNumber(competitionId).getOrNull(number - 1)
		if (!locked || target == null) throw notFound()
		if (target.hostTarget != null) throw conflict()
		target.targetCode = newTargetCode()
		return view(target, assigned(competitionId)[number])
	}
}
