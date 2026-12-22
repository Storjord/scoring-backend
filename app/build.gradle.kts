plugins {
	kotlin("plugin.spring")
	kotlin("plugin.jpa")
	id("org.springframework.boot")
	id("io.spring.dependency-management")
}

dependencies {
	implementation(project(":rules"))
	implementation("org.springframework.boot:spring-boot-starter-actuator")
	implementation("org.springframework.boot:spring-boot-starter-data-jpa")
	implementation("org.springframework.boot:spring-boot-starter-flyway")
	implementation("org.springframework.boot:spring-boot-starter-security")
	implementation("org.springframework.boot:spring-boot-starter-security-oauth2-client")
	implementation("org.flywaydb:flyway-database-postgresql")
	implementation("org.springframework.boot:spring-boot-starter-validation")
	implementation("org.springframework.boot:spring-boot-starter-webmvc")
	implementation("org.jetbrains.kotlin:kotlin-reflect")
	implementation("tools.jackson.module:jackson-module-kotlin")
	runtimeOnly("org.postgresql:postgresql")
	// bootRun starts compose.yaml and connects to it. Not packaged in the jar.
	developmentOnly("org.springframework.boot:spring-boot-docker-compose")
	testImplementation("org.springframework.boot:spring-boot-starter-validation-test")
	testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
	testImplementation("org.springframework.boot:spring-boot-testcontainers")
	testImplementation("org.testcontainers:testcontainers-postgresql")
}

// bootRun runs in app/, and compose.yaml is at the repo root.
tasks.bootRun {
	systemProperty("spring.docker.compose.file", rootProject.file("compose.yaml").path)
	// Local runs use plain HTTP, where a Secure cookie is never sent back.
	systemProperty("server.servlet.session.cookie.secure", "false")
	// A __Host- cookie must be Secure, or browsers drop it.
	systemProperty("server.servlet.session.cookie.name", "SESSION")
	// Target links point to a frontend dev server on this machine (R5).
	systemProperty("frontend.url", "http://localhost:5173")
	// Login goes to the mock Google in compose.yaml, with invented settings (R7).
	// An environment variable of the same name wins over each.
	systemProperty("spring.profiles.active", "mock-login")
	systemProperty("spring.security.oauth2.client.provider.google.issuer-uri", "http://localhost:8090/google")
	systemProperty("google.client-id", System.getenv("GOOGLE_CLIENT_ID") ?: "local")
	systemProperty("google.client-secret", System.getenv("GOOGLE_CLIENT_SECRET") ?: "local")
	systemProperty(
		"organizer.emails",
		System.getenv("ORGANIZER_EMAILS") ?: "arrangor@skive.example,ny@skive.example",
	)
}

// A fixed name, for the Dockerfile to copy.
tasks.bootJar {
	archiveFileName = "app.jar"
}

// Hibernate subclasses entities for lazy loading, and Kotlin classes are final.
allOpen {
	annotation("jakarta.persistence.Entity")
	annotation("jakarta.persistence.MappedSuperclass")
	annotation("jakarta.persistence.Embeddable")
}

// Spring's dependency management pushes our Kotlin version onto detekt's
// classpath. detekt must run on the Kotlin version it was built with.
configurations.matching { it.name == "detekt" }.configureEach {
	resolutionStrategy.eachDependency {
		if (requested.group == "org.jetbrains.kotlin") {
			useVersion(dev.detekt.gradle.plugin.getSupportedKotlinVersion())
		}
	}
}

kover {
	reports {
		filters {
			excludes {
				// main() only starts Spring, and no test calls it.
				classes("no.storjord.scoring.ScoringBackendApplicationKt")
			}
		}
	}
}

pitest {
	// main() only starts Spring, and no test calls it.
	excludedClasses = setOf("no.storjord.scoring.ScoringBackendApplicationKt")
}
