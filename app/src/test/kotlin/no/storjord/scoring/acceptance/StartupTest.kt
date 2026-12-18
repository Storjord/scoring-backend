package no.storjord.scoring.acceptance

import no.storjord.scoring.MockLoginServer
import no.storjord.scoring.PostgresContainer
import no.storjord.scoring.ScoringBackendApplication
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.builder.SpringApplicationBuilder
import org.springframework.boot.jdbc.autoconfigure.JdbcConnectionDetails
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.system.CapturedOutput
import org.springframework.boot.test.system.OutputCaptureExtension
import org.springframework.context.ConfigurableApplicationContext
import org.springframework.context.annotation.Import
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// Starts the whole app the way a deployment does, with settings given on the
// command line, against the test database and the mock Google. The test
// settings give the rest, the mock-login profile included.
@SpringBootTest
@Import(PostgresContainer::class, MockLoginServer::class)
@ExtendWith(OutputCaptureExtension::class)
class StartupTest(
	@Autowired private val database: JdbcConnectionDetails,
	@Value("\${spring.security.oauth2.client.provider.google.issuer-uri}") private val mockIssuer: String,
) {

	private val secret = "Blink-Kogger-Fjaer-73"

	private fun start(vararg settings: String): ConfigurableApplicationContext =
		SpringApplicationBuilder(ScoringBackendApplication::class.java).run(
			"--spring.datasource.url=${database.jdbcUrl}",
			"--spring.datasource.username=${database.username}",
			"--spring.datasource.password=${database.password}",
			"--spring.security.oauth2.client.provider.google.issuer-uri=$mockIssuer",
			"--server.port=0",
			*settings,
		)

	private fun failureMessages(failure: Throwable) =
		generateSequence(failure) { it.cause }.mapNotNull { it.message }.joinToString("\n")

	private fun assertRefusesToStart(setting: String, vararg settings: String) {
		val failure = assertFails { start(*settings).close() }

		assertTrue(setting in failureMessages(failure), failureMessages(failure))
	}

	@Test
	fun `R7 the app refuses to start without GOOGLE_CLIENT_ID`() {
		assertRefusesToStart("GOOGLE_CLIENT_ID", "--google.client-id=")
	}

	@Test
	fun `R7 the app refuses to start without GOOGLE_CLIENT_SECRET`() {
		assertRefusesToStart("GOOGLE_CLIENT_SECRET", "--google.client-secret= ")
	}

	@Test
	fun `R7 the app refuses to start without ORGANIZER_EMAILS`() {
		assertRefusesToStart("ORGANIZER_EMAILS", "--organizer.emails=")
	}

	@Test
	fun `R7 the app refuses to start with an empty allowlist`() {
		assertRefusesToStart("ORGANIZER_EMAILS", "--organizer.emails= , ,")
	}

	@Test
	fun `R7 the app refuses to start with a login other than Google's unless the mock-login profile is on`() {
		assertRefusesToStart("https://accounts.google.com", "--spring.profiles.active=default")
	}

	@Test
	fun `R5 the app refuses to start without FRONTEND_URL`() {
		assertRefusesToStart("FRONTEND_URL", "--frontend.url=")
	}

	@Test
	fun `R7 the client secret is never logged`(output: CapturedOutput) {
		start(
			"--google.client-secret=$secret",
			"--logging.level.org.springframework.security=TRACE",
			"--logging.level.org.springframework.web=TRACE",
			"--logging.level.no.storjord=TRACE",
		).use { app ->
			val port = app.environment.getProperty("local.server.port")!!.toInt()
			val api = Api(port)

			api.login("ada@skive.example")

			assertEquals(200, api.get("/api/me").status)
		}

		assertFalse(secret in output.all)
	}
}
