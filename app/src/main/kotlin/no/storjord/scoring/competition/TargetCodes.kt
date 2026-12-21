package no.storjord.scoring.competition

import no.storjord.scoring.FrontendUrl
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
	private val frontendUrl: FrontendUrl,
) {

	/** The assigned archers of the competition, by target number, each target's by position. */
	private fun assigned(competitionId: UUID) =
		archers.findByCompetitionIdAndTargetNotNullOrderByPosition(competitionId).groupBy { it.target }

	// The link holds the target code, so a phone can join by scanning it (R5).
	private fun view(target: TargetEntity, archers: List<ArcherEntity>?) = Target(
		target.number,
		archers.orEmpty().map(::Archer),
		target.hostTarget,
		target.targetCode,
		target.targetCode?.let { "${frontendUrl.value}/join/$it" },
	)

	@Transactional(readOnly = true)
	fun targets(competitionId: UUID, organizerId: UUID): List<Target> {
		if (competitions.findByIdAndOrganizerId(competitionId, organizerId).isEmpty) throw notFound()
		val assigned = assigned(competitionId)
		return targets.findByCompetitionIdOrderByNumber(competitionId).map { view(it, assigned[it.number]) }
	}

	// A new code stops the old one working. A hosted target has none (R5, R25). Locking
	// the competition keeps a concurrent host target change from slipping in between.
	fun replace(competitionId: UUID, organizerId: UUID, number: Int): Target {
		val locked = competitions.findForUpdateByIdAndOrganizerId(competitionId, organizerId).isPresent
		val target = targets.findByCompetitionIdOrderByNumber(competitionId).getOrNull(number - 1)
		if (!locked || target == null) throw notFound()
		if (target.hostTarget != null) throw conflict()
		target.targetCode = newTargetCode()
		return view(target, assigned(competitionId)[number])
	}
}
