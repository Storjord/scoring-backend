package no.storjord.scoring.competition

import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.springframework.data.jpa.repository.JpaRepository
import java.security.SecureRandom
import java.util.UUID

// Without look-alikes: no 0/O and no 1/I/L (R5).
private const val TARGET_CODE_ALPHABET = "23456789ABCDEFGHJKMNPQRSTUVWXYZ"
private const val TARGET_CODE_LENGTH = 6
private val random = SecureRandom()

/** A random target code. The database keeps codes unique, refusing the change on a clash (R5). */
fun newTargetCode() =
	String(CharArray(TARGET_CODE_LENGTH) { TARGET_CODE_ALPHABET[random.nextInt(TARGET_CODE_ALPHABET.length)] })

// The application assigns the id, so a target has it before it is saved.
// A target has a target code exactly when it isn't hosted (R5, R25).
@Entity
@Table(name = "target")
class TargetEntity(
	@Id val id: UUID,
	val competitionId: UUID,
	val number: Int,
	var hostTarget: Int? = null,
	var targetCode: String? = newTargetCode(),
) {
	/** Sets or removes the host target. A target that stops being hosted gets a new code. */
	fun hostedBy(host: Int?) {
		hostTarget = host
		targetCode = if (host == null) newTargetCode() else null
	}
}

interface TargetRepository : JpaRepository<TargetEntity, UUID> {
	fun findByCompetitionIdOrderByNumber(competitionId: UUID): List<TargetEntity>
}
