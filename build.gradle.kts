plugins {
	kotlin("jvm") version "2.4.21"
	kotlin("plugin.spring") version "2.4.21"
	id("org.springframework.boot") version "4.2.0"
	id("io.spring.dependency-management") version "1.1.7"
	id("dev.detekt") version "2.0.0-alpha.7"
	id("org.jetbrains.kotlinx.kover") version "0.9.11"
	id("info.solidsoft.pitest") version "1.19.0"
}

group = "no.storjord"
version = "0.0.1-SNAPSHOT"

java {
	toolchain {
		languageVersion = JavaLanguageVersion.of(21)
	}
}

repositories {
	mavenCentral()
}

dependencies {
	implementation("org.springframework.boot:spring-boot-starter-validation")
	implementation("org.springframework.boot:spring-boot-starter-webmvc")
	implementation("org.jetbrains.kotlin:kotlin-reflect")
	implementation("tools.jackson.module:jackson-module-kotlin")
	testImplementation("org.springframework.boot:spring-boot-starter-validation-test")
	testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
	testImplementation("org.jetbrains.kotlin:kotlin-test-junit5")
	testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

kotlin {
	compilerOptions {
		freeCompilerArgs.addAll("-Xjsr305=strict", "-Xemit-jvm-type-annotations")
	}
}

tasks.withType<Test> {
	useJUnitPlatform()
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
		verify {
			rule {
				minBound(80)
			}
		}
	}
}

// Mutation testing. Not part of check, because it reruns the tests for every
// mutant. Run it with `gradlew pitest`; CI runs it on pull requests.
pitest {
	pitestVersion = "1.30.2"
	junit5PluginVersion = "1.2.3"
	targetClasses = setOf("no.storjord.scoring.*")
	// main() only starts Spring, and no test calls it.
	excludedClasses = setOf("no.storjord.scoring.ScoringBackendApplicationKt")
	mutationThreshold = 100
	failWhenNoMutations = false
	timestampedReports = false
	outputFormats = setOf("HTML", "XML")
}
