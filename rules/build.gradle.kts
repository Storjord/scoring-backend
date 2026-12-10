import org.springframework.boot.gradle.plugin.SpringBootPlugin

// The scoring rules: plain Kotlin with no Spring, database or clock.
// Only the Kotlin standard library and test libraries belong here.

dependencies {
	// Spring Boot's BOM only picks versions, here for the test libraries, so
	// rules/ tests on the same JUnit as app/. It adds no Spring library.
	testImplementation(platform(SpringBootPlugin.BOM_COORDINATES))
}
