plugins {
	kotlin("plugin.spring")
	kotlin("plugin.jpa")
	id("org.springframework.boot")
	id("io.spring.dependency-management")
}

dependencies {
	implementation(project(":rules"))
	implementation("org.springframework.boot:spring-boot-starter-data-jpa")
	implementation("org.springframework.boot:spring-boot-starter-flyway")
	implementation("org.flywaydb:flyway-database-postgresql")
	implementation("org.springframework.boot:spring-boot-starter-validation")
	implementation("org.springframework.boot:spring-boot-starter-webmvc")
	implementation("org.jetbrains.kotlin:kotlin-reflect")
	implementation("tools.jackson.module:jackson-module-kotlin")
	runtimeOnly("org.postgresql:postgresql")
	testImplementation("org.springframework.boot:spring-boot-starter-validation-test")
	testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
	testImplementation("org.springframework.boot:spring-boot-testcontainers")
	testImplementation("org.testcontainers:testcontainers-postgresql")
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
