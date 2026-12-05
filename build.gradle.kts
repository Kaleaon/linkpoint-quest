// Top-level build file. Versions live in gradle/libs.versions.toml and
// match the Linkpoint-Android trunk's verified set (see docs/SEAM.md).
// Gradle runs on the Linux dev VM since the Dec 4, 2026 IPv4-stack
// fix (`-Djava.net.preferIPv4Stack=true`, see docs/GRADLE-BUILD.md) —
// the first build completed Dec 5, 2026 (BUILD SUCCESSFUL, 15m 58s;
// APK at app/build/outputs/apk/debug/app-debug.apk, gitignored).
// Everything is still UNVERIFIED-ON-DEVICE until a real Quest runs it.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
}
