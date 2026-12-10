package no.storjord.scoring

import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.context.annotation.Bean
import org.testcontainers.postgresql.PostgreSQLContainer

// A real PostgreSQL for tests, started by Testcontainers. Needs Docker.
// Spring reuses one context, and so one container, across the test classes.
@TestConfiguration(proxyBeanMethods = false)
class PostgresContainer {

	@Bean
	@ServiceConnection
	fun postgres() = PostgreSQLContainer("postgres:18")
}
