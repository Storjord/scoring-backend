package no.storjord.scoring.login

import jakarta.servlet.DispatcherType
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.env.Environment
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.security.authentication.AuthenticationManager
import org.springframework.security.authentication.ProviderManager
import org.springframework.security.authentication.dao.DaoAuthenticationProvider
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.core.userdetails.User
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.provisioning.InMemoryUserDetailsManager
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.HttpStatusEntryPoint
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler
import org.springframework.security.web.context.HttpSessionSecurityContextRepository
import org.springframework.security.web.context.SecurityContextRepository
import org.springframework.security.web.csrf.CookieCsrfTokenRepository
import org.springframework.security.web.csrf.CsrfTokenRepository

/**
 * Every request needs a login except POST /api/login (R7). The session lives in
 * a cookie whose flags are set in application.properties. CSRF uses Spring's SPA
 * mode: every response sets the XSRF-TOKEN cookie, and every call except GET
 * must send it back in the X-XSRF-TOKEN header, login included.
 */
@Configuration(proxyBeanMethods = false)
class SecurityConfig {

	@Bean
	fun securityContextRepository(): SecurityContextRepository = HttpSessionSecurityContextRepository()

	// The frontend reads the token from this cookie, so it can't be HttpOnly.
	@Bean
	fun csrfTokenRepository(): CsrfTokenRepository = CookieCsrfTokenRepository.withHttpOnlyFalse()

	@Bean
	fun securityFilterChain(
		http: HttpSecurity,
		contexts: SecurityContextRepository,
		csrfTokens: CsrfTokenRepository,
	): SecurityFilterChain =
		http
			.authorizeHttpRequests {
				it.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
				it.requestMatchers(HttpMethod.POST, "/api/login").permitAll()
				it.anyRequest().authenticated()
			}
			.csrf {
				it.spa()
				it.csrfTokenRepository(csrfTokens)
			}
			.securityContext { it.securityContextRepository(contexts) }
			// Nothing redirects after login, so don't keep a session per refused call.
			.requestCache { it.disable() }
			.exceptionHandling { it.authenticationEntryPoint(HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)) }
			.logout {
				it.logoutUrl("/api/logout")
				it.logoutSuccessHandler(HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT))
			}
			.build()

	/**
	 * The one account, from ORGANIZER_USERNAME and ORGANIZER_PASSWORD, with no defaults.
	 * Only the BCrypt hash of the password is kept.
	 */
	@Bean
	fun authenticationManager(environment: Environment): AuthenticationManager {
		val username = environment.getProperty("organizer.username")
		val password = environment.getProperty("organizer.password")
		check(!username.isNullOrBlank()) { "Set ORGANIZER_USERNAME to the organizer's username" }
		check(!password.isNullOrBlank()) { "Set ORGANIZER_PASSWORD to the organizer's password" }
		val encoder = BCryptPasswordEncoder()
		val account = User.withUsername(username).password(encoder.encode(password)).build()
		val provider = DaoAuthenticationProvider(InMemoryUserDetailsManager(account))
		provider.setPasswordEncoder(encoder)
		return ProviderManager(provider)
	}
}
