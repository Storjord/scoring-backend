package no.storjord.scoring.competition

import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

// The application assigns the id, so a target has it before it is saved.
@Entity
@Table(name = "target")
class TargetEntity(
	@Id val id: UUID,
	val competitionId: UUID,
	val number: Int,
	var hostTarget: Int? = null,
)

interface TargetRepository : JpaRepository<TargetEntity, UUID> {
	fun findByCompetitionIdOrderByNumber(competitionId: UUID): List<TargetEntity>
}
