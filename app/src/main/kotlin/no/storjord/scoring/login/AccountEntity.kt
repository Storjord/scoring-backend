package no.storjord.scoring.login

import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.util.UUID

// Only Accounts reads it; logins write it with an upsert in AccountRepository.
@Entity
@Table(name = "account")
class AccountEntity(
	@Id val id: UUID,
	val googleSub: String,
	val email: String,
	val name: String,
)
