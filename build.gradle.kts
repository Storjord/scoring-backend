import info.solidsoft.gradle.pitest.PitestPluginExtension
import kotlinx.kover.gradle.plugin.dsl.KoverProjectExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension

// Shared build settings. Each module adds its own dependencies:
// rules/ is plain Kotlin, app/ is the Spring Boot application. See ADR 0001.
plugins {
	kotlin("jvm") version "2.4.21" apply false
	kotlin("plugin.spring") version "2.4.21" apply false
	kotlin("plugin.jpa") version "2.4.21" apply false
	id("org.springframework.boot") version "4.2.0" apply false
	id("io.spring.dependency-management") version "1.1.7" apply false
	id("dev.detekt") version "2.0.0-alpha.7" apply false
	id("org.jetbrains.kotlinx.kover") version "0.9.11" apply false
	id("info.solidsoft.pitest") version "1.19.0" apply false
}

subprojects {
	apply(plugin = "org.jetbrains.kotlin.jvm")
	apply(plugin = "dev.detekt")
	apply(plugin = "org.jetbrains.kotlinx.kover")
	apply(plugin = "info.solidsoft.pitest")

	group = "no.storjord"
	version = "0.0.1-SNAPSHOT"

	repositories {
		mavenCentral()
	}

	configure<JavaPluginExtension> {
		toolchain {
			languageVersion = JavaLanguageVersion.of(21)
		}
	}

	configure<KotlinJvmProjectExtension> {
		compilerOptions {
			freeCompilerArgs.addAll("-Xjsr305=strict", "-Xemit-jvm-type-annotations")
		}
	}

	dependencies {
		"testImplementation"("org.jetbrains.kotlin:kotlin-test-junit5")
		"testRuntimeOnly"("org.junit.platform:junit-platform-launcher")
	}

	tasks.withType<Test> {
		useJUnitPlatform()
	}

	configure<KoverProjectExtension> {
		reports {
			verify {
				rule {
					minBound(80)
				}
			}
		}
	}

	// Mutation testing. Not part of check, because it reruns the tests for every
	// mutant. Run it with `gradlew pitest`; CI runs it on pull requests.
	configure<PitestPluginExtension> {
		pitestVersion = "1.30.2"
		junit5PluginVersion = "1.2.3"
		targetClasses = setOf("no.storjord.scoring.*")
		mutationThreshold = 100
		// Kotlin adds null checks to values from Java code. They can never fail,
		// so no test can kill a mutant that removes one. David agreed (#3).
		avoidCallsTo = setOf("kotlin.jvm.internal")
		failWhenNoMutations = false
		timestampedReports = false
		outputFormats = setOf("HTML", "XML")
		// Pitest swaps each mutant into a long-running test JVM. A method the JIT has
		// already inlined into compiled code, such as a getter Jackson calls, keeps
		// running the original there, so a mutant can survive only on some runs (#34).
		// Never inlining our own methods makes every mutant run. A file, because the
		// plugin splits jvmArgs at commas and spaces.
		jvmArgs = listOf("-XX:CompileCommandFile=" + rootProject.file("pitest-jit.txt").absolutePath)
	}
}
