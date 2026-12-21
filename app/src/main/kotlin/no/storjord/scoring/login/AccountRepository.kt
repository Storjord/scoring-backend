package no.storjord.scoring.login

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.transaction.annotation.Transactional
import java.util.Optional
import java.util.UUID

interface AccountRepository : JpaRepository<AccountEntity, UUID> {
	@Query("select id from account where google_sub = :googleSub", nativeQuery = true)
	fun idOf(googleSub: String): Optional<UUID>

	// One statement, so two logins of a new account at once can't both insert it.
	@Transactional
	@Modifying
	@Query(
		"""
		insert into account (id, google_sub, email, name) values (:id, :googleSub, :email, :name)
		on conflict (google_sub) do update set email = excluded.email, name = excluded.name
		""",
		nativeQuery = true,
	)
	fun upsert(id: UUID, googleSub: String, email: String, name: String)
}
