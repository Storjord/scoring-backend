package no.storjord.scoring.login

import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.core.oidc.user.OidcUser
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

// Never null: only an account with an email on the allowlist logs in.
class Account(val name: String?, val email: String?)

// Google may send no name; the email stands in for it.
fun OidcUser.displayName(): String? = fullName ?: email

@RestController
class AccountController {

	@GetMapping("/api/me")
	fun me(@AuthenticationPrincipal google: OidcUser) = Account(google.displayName(), google.email)
}
