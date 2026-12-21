package no.storjord.scoring.login

import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.util.UUID

// Only what is read back. Logins write the whole row with an upsert in AccountRepository.
@Entity
@Table(name = "account")
class AccountEntity(
	@Id val id: UUID,
	val name: String,
)
