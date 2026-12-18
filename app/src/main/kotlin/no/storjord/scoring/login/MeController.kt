package no.storjord.scoring.login

import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.core.oidc.user.OidcUser
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

// Never null: only an account with an email on the allowlist logs in.
class Me(val name: String?, val email: String?)

@RestController
class MeController {

	// Google may send no name; the email stands in for it.
	@GetMapping("/api/me")
	fun me(@AuthenticationPrincipal account: OidcUser) = Me(account.fullName ?: account.email, account.email)
}
