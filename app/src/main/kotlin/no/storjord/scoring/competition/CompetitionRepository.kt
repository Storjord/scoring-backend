package no.storjord.scoring.competition

import org.springframework.data.jpa.repository.JpaRepository
import java.util.Optional
import java.util.UUID

interface CompetitionRepository : JpaRepository<CompetitionEntity, UUID> {
	fun findByIdAndOrganizer(id: UUID, organizer: String): Optional<CompetitionEntity>
}
