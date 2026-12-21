package no.storjord.scoring.competition

import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import java.util.Optional
import java.util.UUID

interface CompetitionRepository : JpaRepository<CompetitionEntity, UUID> {
	fun findByIdAndOrganizerId(id: UUID, organizerId: UUID): Optional<CompetitionEntity>

	// Locks the competition's row until the transaction ends, so changes to its setup happen one at a time.
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	fun findForUpdateByIdAndOrganizerId(id: UUID, organizerId: UUID): Optional<CompetitionEntity>
}
