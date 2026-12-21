package no.storjord.scoring.competition

import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.LocalDate
import java.util.UUID

// The application assigns the id, so a competition has it before it is saved.
@Entity
@Table(name = "competition")
class CompetitionEntity(
	@Id val id: UUID,
	val name: String,
	val date: LocalDate,
	// The account that created it (R30).
	val organizerId: UUID,
)
