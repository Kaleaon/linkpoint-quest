// Top-level build file. Versions live in gradle/libs.versions.toml and
// match the Linkpoint-Android trunk's verified set (see docs/SEAM.md).
// Gradle does not run on the Linux dev VM (documented daemon
// limitation) — these files are written, not built, here and are
// UNVERIFIED until a real Gradle build runs.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
}
