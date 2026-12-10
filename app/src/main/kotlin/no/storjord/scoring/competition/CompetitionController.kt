package no.storjord.scoring.competition

import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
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
	@field:NotBlank val name: String?,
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

	@GetMapping("/{id}")
	fun find(@PathVariable id: UUID): ResponseEntity<Competition> =
		ResponseEntity.of(competitions.findById(id).map(::Competition))
}
