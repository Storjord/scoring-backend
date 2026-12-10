plugins {
	kotlin("plugin.spring")
	id("org.springframework.boot")
	id("io.spring.dependency-management")
}

dependencies {
	implementation(project(":rules"))
	implementation("org.springframework.boot:spring-boot-starter-validation")
	implementation("org.springframework.boot:spring-boot-starter-webmvc")
	implementation("org.jetbrains.kotlin:kotlin-reflect")
	implementation("tools.jackson.module:jackson-module-kotlin")
	testImplementation("org.springframework.boot:spring-boot-starter-validation-test")
	testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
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
