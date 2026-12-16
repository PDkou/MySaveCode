plugins { kotlin("jvm") }
// v0.70: must match app/build.gradle.kts's jvmToolchain(17) -- this module
// used to be pinned to 21 with no ill effect, since plain Kotlin-to-Kotlin
// cross-module compilation doesn't strictly validate class file bytecode
// versions. Adding Room+kapt to :app surfaced the mismatch for the first
// time: kapt's stub-generation step compiles via javac, which DOES reject
// loading a dependency jar whose class files report a newer bytecode
// version (65/JDK21) than the javac instance's own target (61/JDK17),
// failing with "bad class file ... wrong version 65.0, should be 61.0"
// on every `core` type referenced from :app (AppUsageEvent, DetectedIncident,
// IncidentType, Rarity, DailyUsageSummary, ...).
kotlin { jvmToolchain(17) }

// v0.150: DetectorRegression.kt/DetectorSmoke.kt used to be plain main()
// functions with zero test-framework annotations -- `gradle :core:test`
// happily compiled them but never actually executed a single check()
// inside them (confirmed by reproducing the test task in isolation: it
// reported "0 tests, 0 failures" every time). kotlin("test") resolves to
// kotlin-test-junit (JUnit4) for a plain kotlin("jvm") module with no
// further config needed -- no useJUnitPlatform() call required.
dependencies {
    testImplementation(kotlin("test"))
}
