import org.springframework.boot.gradle.plugin.SpringBootPlugin

// The scoring rules: plain Kotlin with no Spring, database or clock.
// Only the Kotlin standard library, ICU4J and test libraries belong here.

dependencies {
	// Names sort with the same ICU rules as PostgreSQL, so the ranking and the
	// archer list agree (R23, R28). The JDK's Collator skips spaces and hyphens.
	implementation("com.ibm.icu:icu4j:79.1")

	// Spring Boot's BOM only picks versions, here for the test libraries, so
	// rules/ tests on the same JUnit as app/. It adds no Spring library.
	testImplementation(platform(SpringBootPlugin.BOM_COORDINATES))
}
