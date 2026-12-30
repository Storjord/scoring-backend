package no.storjord.scoring.competition

import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import java.util.Optional
import java.util.UUID

interface CompetitionRepository : JpaRepository<CompetitionEntity, UUID> {
	fun findByIdAndOrganizerId(id: UUID, organizerId: UUID): Optional<CompetitionEntity>

	// Newest first, then by name in Norwegian order. The id only keeps the order the same when both are equal (R33).
	// The collation is here, not on the column: changing the column's breaks the queries the old version has
	// prepared, and it keeps serving during a deploy (ADR 0003).
	@Query(
		"""
		select c from CompetitionEntity c where c.organizerId = :organizerId
		order by c.date desc, collate(c.name as nb_no_ignore_case), c.id
		""",
	)
	fun listByOrganizerId(organizerId: UUID): List<CompetitionEntity>

	// Locks the competition's row until the transaction ends, so changes to its setup happen one at a time.
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	fun findForUpdateByIdAndOrganizerId(id: UUID, organizerId: UUID): Optional<CompetitionEntity>
}
