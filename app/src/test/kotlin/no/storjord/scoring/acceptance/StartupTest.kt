package no.storjord.scoring.acceptance

import no.storjord.scoring.PostgresContainer
import no.storjord.scoring.ScoringBackendApplication
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.springframework.beans.factory.annotation.Autowired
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
// command line, against the test database.
@SpringBootTest
@Import(PostgresContainer::class)
@ExtendWith(OutputCaptureExtension::class)
class StartupTest(@Autowired private val database: JdbcConnectionDetails) {

	private val password = "Blink-Kogger-Fjaer-73"

	private fun start(vararg settings: String): ConfigurableApplicationContext =
		SpringApplicationBuilder(ScoringBackendApplication::class.java).run(
			"--spring.datasource.url=${database.jdbcUrl}",
			"--spring.datasource.username=${database.username}",
			"--spring.datasource.password=${database.password}",
			"--server.port=0",
			*settings,
		)

	private fun failureMessages(failure: Throwable) =
		generateSequence(failure) { it.cause }.mapNotNull { it.message }.joinToString("\n")

	@Test
	fun `R7 the app refuses to start without ORGANIZER_USERNAME`() {
		val failure = assertFails { start("--organizer.username=", "--organizer.password=$password").close() }

		assertTrue("ORGANIZER_USERNAME" in failureMessages(failure), failureMessages(failure))
	}

	@Test
	fun `R7 the app refuses to start without ORGANIZER_PASSWORD`() {
		val failure = assertFails { start("--organizer.username=ada.pil", "--organizer.password=").close() }

		assertTrue("ORGANIZER_PASSWORD" in failureMessages(failure), failureMessages(failure))
	}

	@Test
	fun `R5 the app refuses to start without FRONTEND_URL`() {
		val failure = assertFails {
			start("--organizer.username=ada.pil", "--organizer.password=$password", "--frontend.url=").close()
		}

		assertTrue("FRONTEND_URL" in failureMessages(failure), failureMessages(failure))
	}

	@Test
	fun `R7 the password is never logged`(output: CapturedOutput) {
		start(
			"--organizer.username=ada.pil",
			"--organizer.password=$password",
			"--logging.level.org.springframework.security=TRACE",
			"--logging.level.no.storjord=TRACE",
		).use { app ->
			val port = app.environment.getProperty("local.server.port")!!.toInt()

			assertEquals(204, Api(port).login("ada.pil", password).status)
			assertEquals(401, Api(port).login("ada.pil", "$password-wrong").status)
		}

		assertFalse(password in output.all)
	}
}
