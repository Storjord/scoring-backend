// The scoring rules: plain Kotlin with no Spring, database or clock.
// Only the Kotlin standard library and test libraries belong here.

dependencies {
	// The same JUnit as app/, where Spring Boot picks the version.
	testImplementation(platform("org.junit:junit-bom:6.1.3"))
}
