package no.storjord.scoring.competition

import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size
import org.hibernate.exception.ConstraintViolationException
import org.hibernate.exception.ConstraintViolationException.ConstraintKind
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.security.Principal
import java.util.UUID

class NewArcher(
	// No control characters: PostgreSQL refuses a zero byte, and a name is one line.
	@field:NotBlank @field:Size(max = 100) @field:Pattern(regexp = "\\P{Cntrl}*") val name: String?,
	@field:NotNull @field:Pattern(regexp = "recurve|compound") val bowType: String?,
	// Only ASCII digits, and never trimmed: " 4711" is a typing mistake (R28).
	@field:NotNull @field:Pattern(regexp = "[0-9]{4}") val membershipNumber: String?,
)

// Assignments come with targets, in the next pull request, so they are always null for now.
// A field, not a getter: a getter that always returns null gives pitest a mutant no test can kill.
class Archer(val id: UUID, val name: String, val bowType: String, val membershipNumber: String) {
	@JvmField val assignment: Nothing? = null

	constructor(entity: ArcherEntity) : this(entity.id, entity.name, entity.bowType, entity.membershipNumber)
}

// Every endpoint answers 404 for a competition that is another organizer's or doesn't exist (R33).
@RestController
@RequestMapping("/api/competitions/{competitionId}/archers")
class ArcherController(
	private val competitions: CompetitionRepository,
	private val archers: ArcherRepository,
) {

	private fun owns(competitionId: UUID, organizer: Principal) =
		competitions.findByIdAndOrganizer(competitionId, organizer.name).isPresent

	// The unique key on membership number decides, so two calls at once can't both pass (R28).
	// The id is a random UUID, so that key is the only unique one that can fail.
	@PostMapping
	fun register(
		@PathVariable competitionId: UUID,
		@Valid @RequestBody body: NewArcher,
		organizer: Principal,
	): ResponseEntity<Archer> {
		if (!owns(competitionId, organizer)) return ResponseEntity.notFound().build()
		val entity = ArcherEntity(UUID.randomUUID(), competitionId, body.name!!, body.bowType!!, body.membershipNumber!!)
		return try {
			archers.saveAndFlush(entity)
			ResponseEntity.status(HttpStatus.CREATED).body(Archer(entity))
		} catch (e: DataIntegrityViolationException) {
			if ((e.cause as? ConstraintViolationException)?.kind != ConstraintKind.UNIQUE) throw e
			ResponseEntity.status(HttpStatus.CONFLICT).build()
		}
	}

	@GetMapping
	fun list(@PathVariable competitionId: UUID, organizer: Principal): ResponseEntity<List<Archer>> {
		if (!owns(competitionId, organizer)) return ResponseEntity.notFound().build()
		return ResponseEntity.ok(archers.findByCompetitionIdOrderByNameAscMembershipNumberAsc(competitionId).map(::Archer))
	}

	// Deleting is allowed until the competition's first entry (R31). Entries come in #5.
	@DeleteMapping("/{archerId}")
	fun delete(
		@PathVariable competitionId: UUID,
		@PathVariable archerId: UUID,
		organizer: Principal,
	): ResponseEntity<Unit> {
		if (!owns(competitionId, organizer)) return ResponseEntity.notFound().build()
		return archers.findByIdAndCompetitionId(archerId, competitionId)
			.map { archer ->
				archers.delete(archer)
				ResponseEntity.noContent().build<Unit>()
			}
			.orElse(ResponseEntity.notFound().build())
	}
}
