package no.storjord.scoring.competition

import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import java.util.Optional
import java.util.UUID

interface CompetitionRepository : JpaRepository<CompetitionEntity, UUID> {
	fun findByIdAndOrganizer(id: UUID, organizer: String): Optional<CompetitionEntity>

	// Locks the competition's row until the transaction ends, so changes to its setup happen one at a time.
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	fun findForUpdateByIdAndOrganizer(id: UUID, organizer: String): Optional<CompetitionEntity>
}
