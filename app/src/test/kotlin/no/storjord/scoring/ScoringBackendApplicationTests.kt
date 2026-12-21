package no.storjord.scoring

import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import

@SpringBootTest
@Import(PostgresContainer::class, MockLoginServer::class)
class ScoringBackendApplicationTests {

	@Test
	fun contextLoads() {
		// Passes when the Spring context starts against real PostgreSQL:
		// Flyway migrates, and Hibernate validates the entities against the schema.
	}

}
