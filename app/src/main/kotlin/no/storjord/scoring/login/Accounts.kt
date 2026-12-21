package no.storjord.scoring.login

import org.springframework.stereotype.Service
import java.security.Principal
import java.util.UUID

/**
 * The accounts that have logged in. An account is known by Google's id for it,
 * which is the login's Principal name. Its email and name are only for display,
 * and are refreshed at each login.
 */
@Service
class Accounts(private val accounts: AccountRepository) {

	fun remember(googleSub: String, email: String, name: String) =
		accounts.upsert(UUID.randomUUID(), googleSub, email, name)

	// Every login is remembered before its session starts, so the account exists.
	fun idOf(login: Principal): UUID = accounts.findByGoogleSub(login.name).orElseThrow().id

	fun nameOf(id: UUID): String = accounts.findById(id).orElseThrow().name
}
