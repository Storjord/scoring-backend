package no.storjord.scoring.login

import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.authentication.AuthenticationManager
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.AuthenticationException
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy
import org.springframework.security.web.context.SecurityContextRepository
import org.springframework.security.web.csrf.CsrfAuthenticationStrategy
import org.springframework.security.web.csrf.CsrfToken
import org.springframework.security.web.csrf.CsrfTokenRepository
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController

// Not a data class, so its toString never prints the password.
class LoginRequest(val username: String, val password: String)

@RestController
class LoginController(
	private val authenticationManager: AuthenticationManager,
	private val contexts: SecurityContextRepository,
	csrfTokens: CsrfTokenRepository,
) {
	// A new session id and a new CSRF token at each login, so neither can be planted.
	private val sessionIds = ChangeSessionIdAuthenticationStrategy()
	private val csrf = CsrfAuthenticationStrategy(csrfTokens)

	@PostMapping("/api/login")
	fun login(
		@RequestBody body: LoginRequest,
		request: HttpServletRequest,
		response: HttpServletResponse,
	): ResponseEntity<Unit> {
		val authentication = authenticationManager.authenticate(
			UsernamePasswordAuthenticationToken.unauthenticated(body.username, body.password),
		)
		sessionIds.onAuthentication(authentication, request, response)
		csrf.onAuthentication(authentication, request, response)
		// Reading the new token makes the response set its cookie, so the
		// frontend's next call has one.
		(request.getAttribute(CsrfToken::class.java.name) as CsrfToken).token
		val context = SecurityContextHolder.createEmptyContext()
		context.authentication = authentication
		contexts.saveContext(context, request, response)
		return ResponseEntity.noContent().build()
	}

	// The same answer for a wrong password and an unknown user.
	@ExceptionHandler(AuthenticationException::class)
	fun refused(): ResponseEntity<Unit> = ResponseEntity.status(HttpStatus.UNAUTHORIZED).build()
}
