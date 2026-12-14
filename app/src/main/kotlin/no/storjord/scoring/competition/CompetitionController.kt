package no.storjord.scoring.competition

import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.net.URI
import java.security.Principal
import java.time.LocalDate
import java.util.UUID

class NewCompetition(
	// No control characters: PostgreSQL refuses a zero byte, and a name is one line.
	@field:NotBlank @field:Size(max = 100) @field:Pattern(regexp = "\\P{Cntrl}*") val name: String?,
	@field:NotNull val date: LocalDate?,
)

class Competition(val id: UUID, val name: String, val date: LocalDate, val organizer: String) {
	constructor(entity: CompetitionEntity) : this(entity.id, entity.name, entity.date, entity.organizer)
}

@RestController
@RequestMapping("/api/competitions")
class CompetitionController(private val competitions: CompetitionRepository) {

	// Whoever creates a competition becomes its organizer (R30).
	@PostMapping
	fun create(@Valid @RequestBody body: NewCompetition, organizer: Principal): ResponseEntity<Competition> {
		val entity = CompetitionEntity(UUID.randomUUID(), body.name!!, body.date!!, organizer.name)
		competitions.save(entity)
		return ResponseEntity.created(URI.create("/api/competitions/${entity.id}")).body(Competition(entity))
	}

	// Another organizer's competition answers as if it didn't exist (R33).
	@GetMapping("/{id}")
	fun find(@PathVariable id: UUID, organizer: Principal): ResponseEntity<Competition> =
		ResponseEntity.of(competitions.findByIdAndOrganizer(id, organizer.name).map(::Competition))
}
