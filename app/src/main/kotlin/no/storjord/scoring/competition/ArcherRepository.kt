package no.storjord.scoring.competition

import org.springframework.data.jpa.repository.JpaRepository
import java.util.Optional
import java.util.UUID

interface ArcherRepository : JpaRepository<ArcherEntity, UUID> {
	fun findByCompetitionIdOrderByNameAscMembershipNumberAsc(competitionId: UUID): List<ArcherEntity>

	fun findByIdAndCompetitionId(id: UUID, competitionId: UUID): Optional<ArcherEntity>
}
