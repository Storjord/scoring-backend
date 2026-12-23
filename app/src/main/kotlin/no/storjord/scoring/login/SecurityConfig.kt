package no.storjord.scoring.login

import jakarta.servlet.DispatcherType
import no.storjord.scoring.FrontendUrl
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.env.Environment
import org.springframework.core.env.Profiles
import org.springframework.http.HttpStatus
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.oauth2.client.CommonOAuth2Provider
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository
import org.springframework.security.oauth2.client.registration.ClientRegistrations
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService
import org.springframework.security.oauth2.core.OAuth2AuthenticationException
import org.springframework.security.oauth2.core.OAuth2ErrorCodes
import org.springframework.security.oauth2.core.oidc.user.OidcUser
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.HttpStatusEntryPoint
import org.springframework.security.web.authentication.SimpleUrlAuthenticationFailureHandler
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler
import org.springframework.security.web.csrf.CookieCsrfTokenRepository

private const val GOOGLE = "https://accounts.google.com"

/**
 * Accounts log in with Google, and only those whose verified email is on the
 * allowlist (R7). The browser starts at /oauth2/authorization/google and comes
 * back to the frontend: to FRONTEND_URL, or to FRONTEND_URL/?login=refused with
 * no reason, so nothing leaks about who is on the allowlist. Every /api call
 * needs a login. The session lives in a cookie whose flags are set in
 * application.properties. CSRF works as in Spring's SPA mode: every response sets
 * the XSRF-TOKEN cookie, and every call except GET must send it back in the
 * X-XSRF-TOKEN header. Unlike SPA mode, a form field doesn't count.
 */
@Configuration(proxyBeanMethods = false)
class SecurityConfig {

	/**
	 * Google, from GOOGLE_CLIENT_ID and GOOGLE_CLIENT_SECRET, with no defaults. Another
	 * login server is taken only with the mock-login profile, for tests and local runs.
	 */
	@Bean
	fun clientRegistrations(environment: Environment): ClientRegistrationRepository {
		val clientId = environment.getProperty("google.client-id")
		val clientSecret = environment.getProperty("google.client-secret")
		check(!clientId.isNullOrBlank()) { "Set GOOGLE_CLIENT_ID to the app's OAuth client id at Google" }
		check(!clientSecret.isNullOrBlank()) { "Set GOOGLE_CLIENT_SECRET to the app's OAuth client secret at Google" }
		val issuer = environment.getProperty("spring.security.oauth2.client.provider.google.issuer-uri", GOOGLE)
		check(issuer == GOOGLE || environment.acceptsProfiles(Profiles.of("mock-login"))) {
			"The login must be Google's, $GOOGLE, unless the mock-login profile is on"
		}
		val google = if (issuer == GOOGLE) {
			CommonOAuth2Provider.GOOGLE.getBuilder("google")
		} else {
			ClientRegistrations.fromIssuerLocation(issuer)
				.registrationId("google")
				.redirectUri("{baseUrl}/{action}/oauth2/code/{registrationId}")
		}
		return InMemoryClientRegistrationRepository(
			google.clientId(clientId).clientSecret(clientSecret).scope("openid", "email", "profile").build(),
		)
	}

	/** The allowlist, from ORGANIZER_EMAILS, comma-separated, with no default. */
	@Bean
	fun allowlist(environment: Environment): Allowlist {
		val emails = environment.getProperty("organizer.emails").orEmpty()
			.split(',').map { it.trim() }.filter { it.isNotEmpty() }
		check(emails.isNotEmpty()) { "Set ORGANIZER_EMAILS to the emails allowed to log in, comma-separated" }
		return Allowlist(emails)
	}

	@Bean
	fun securityFilterChain(
		http: HttpSecurity,
		allowlist: Allowlist,
		accounts: Accounts,
		frontendUrl: FrontendUrl,
	): SecurityFilterChain =
		http
			.authorizeHttpRequests {
				it.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
				// The host's health check, before it sends traffic to a new version (#23).
				it.requestMatchers("/actuator/health").permitAll()
				it.anyRequest().authenticated()
			}
			.oauth2Login {
				it.userInfoEndpoint { userInfo -> userInfo.oidcUserService(onlyAllowed(allowlist, accounts)) }
				// With no request cache and no target parameter, success always lands here.
				it.successHandler(SimpleUrlAuthenticationSuccessHandler(frontendUrl.value))
				it.failureHandler(SimpleUrlAuthenticationFailureHandler("${frontendUrl.value}/?login=refused"))
			}
			// The frontend reads the token from this cookie, so it can't be HttpOnly.
			.csrf {
				it.csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
				it.csrfTokenRequestHandler(HeaderOnlyCsrfTokenRequestHandler())
			}
			// Login always lands on the frontend, so don't keep a session per refused call.
			.requestCache { it.disable() }
			.exceptionHandling { it.authenticationEntryPoint(HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)) }
			// Ends our session only, not the one at Google.
			.logout {
				it.logoutUrl("/api/logout")
				it.logoutSuccessHandler(HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT))
			}
			.build()

	// An allowed login is remembered as an account, with its email and name refreshed.
	private fun onlyAllowed(allowlist: Allowlist, accounts: Accounts): OAuth2UserService<OidcUserRequest, OidcUser> {
		val google = OidcUserService()
		return OAuth2UserService { request ->
			val account = google.loadUser(request)
			if (account.emailVerified != true || account.email !in allowlist) {
				throw OAuth2AuthenticationException(OAuth2ErrorCodes.ACCESS_DENIED)
			}
			// Past the allowlist, the email is known.
			accounts.remember(account.name, account.email!!, account.displayName()!!)
			account
		}
	}
}
