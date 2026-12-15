package no.storjord.scoring.competition

import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.util.UUID

// The application assigns the id, so an archer has it before it is saved.
@Entity
@Table(name = "archer")
class ArcherEntity(
	@Id val id: UUID,
	val competitionId: UUID,
	val name: String,
	val bowType: String,
	val membershipNumber: String,
	// The assignment: both set, or both null (R25).
	var target: Int? = null,
	var position: String? = null,
)
