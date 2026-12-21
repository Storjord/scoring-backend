package no.storjord.scoring.competition

import jakarta.validation.Valid
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Pattern
import no.storjord.scoring.login.Accounts
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.security.Principal
import java.util.UUID

// The hall holds at most this many targets (R29).
const val MAX_TARGETS = 50L

class TargetCount(@field:NotNull @field:Min(0) @field:Max(MAX_TARGETS) val count: Int?)

// A target below 1 is never valid, so it is a 400. One above n is checked against the setup (409).
class NewAssignment(
	@field:NotNull @field:Min(1) val target: Int?,
	@field:NotNull @field:Pattern(regexp = "[A-D]") val position: String?,
)

class NewHostTarget(@field:NotNull @field:Min(1) val target: Int?)

@RestController
@RequestMapping("/api/competitions/{competitionId}")
class TargetController(
	private val setup: TargetSetup,
	private val codes: TargetCodes,
	private val accounts: Accounts,
) {

	@GetMapping("/targets")
	fun list(@PathVariable competitionId: UUID, organizer: Principal) =
		codes.targets(competitionId, accounts.idOf(organizer))

	@PutMapping("/targets")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	fun count(@PathVariable competitionId: UUID, @Valid @RequestBody body: TargetCount, organizer: Principal) =
		setup.count(competitionId, accounts.idOf(organizer), body.count!!)

	@PutMapping("/archers/{archerId}/assignment")
	fun assign(
		@PathVariable competitionId: UUID,
		@PathVariable archerId: UUID,
		@Valid @RequestBody body: NewAssignment,
		organizer: Principal,
	) = setup.assign(competitionId, accounts.idOf(organizer), archerId, body.target!!, body.position!!)

	@DeleteMapping("/archers/{archerId}/assignment")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	fun unassign(@PathVariable competitionId: UUID, @PathVariable archerId: UUID, organizer: Principal) =
		setup.unassign(competitionId, accounts.idOf(organizer), archerId)

	@PutMapping("/targets/{number}/host-target")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	fun host(
		@PathVariable competitionId: UUID,
		@PathVariable number: Int,
		@Valid @RequestBody body: NewHostTarget,
		organizer: Principal,
	) = setup.host(competitionId, accounts.idOf(organizer), number, body.target!!)

	@PostMapping("/targets/{number}/target-code")
	fun newTargetCode(@PathVariable competitionId: UUID, @PathVariable number: Int, organizer: Principal) =
		codes.replace(competitionId, accounts.idOf(organizer), number)

	@DeleteMapping("/targets/{number}/host-target")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	fun unhost(@PathVariable competitionId: UUID, @PathVariable number: Int, organizer: Principal) =
		setup.unhost(competitionId, accounts.idOf(organizer), number)
}
