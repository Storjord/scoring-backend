package no.storjord.scoring

import org.springframework.boot.test.context.TestConfiguration
import org.springframework.context.annotation.Bean
import org.springframework.test.context.DynamicPropertyRegistrar
import org.testcontainers.containers.GenericContainer
import org.testcontainers.containers.wait.strategy.Wait

/**
 * A mock Google for tests: an OpenID Connect server, started by Testcontainers,
 * whose login form takes any user and claims. Needs Docker. The app's Google
 * login points at it, which the mock-login profile allows.
 */
@TestConfiguration(proxyBeanMethods = false)
class MockLoginServer {

	// Its own type, as PostgreSQL's container is a GenericContainer too.
	class Container : GenericContainer<Container>("ghcr.io/navikt/mock-oauth2-server:3.0.1")

	@Bean
	fun mockLoginContainer(): Container =
		Container()
			.withExposedPorts(PORT)
			.waitingFor(Wait.forHttp("/google/.well-known/openid-configuration"))

	@Bean
	fun mockLoginIssuer(mock: Container) = DynamicPropertyRegistrar {
		it.add("spring.security.oauth2.client.provider.google.issuer-uri") {
			"http://${mock.host}:${mock.getMappedPort(PORT)}/google"
		}
	}

	private companion object {
		const val PORT = 8080
	}
}
