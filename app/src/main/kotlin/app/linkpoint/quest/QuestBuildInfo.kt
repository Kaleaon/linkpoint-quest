package app.linkpoint.quest

/**
 * The shell's build version, sent as the login `version` so
 * the grid sees the real build, not the trunk fallback
 * (`ViewerIdentity.VERSION`).
 *
 * Single source of truth (M6 step 908,
 * docs/M6-BUILD-VERSION.md): the `versionName` /
 * `versionCode` declared in `app/build.gradle.kts` are what
 * AGP stamps into the installed package, and
 * `questPackageVersionName` (QuestPackageVersion.kt) reads
 * that installed value back through PackageManager — so
 * login, Horizon settings, and any future about /
 * self-update surface all report the same identity and
 * cannot drift apart the way a hand-synced constant could
 * (the M1 constant sat unchanged through M6 step 907).
 * `BuildConfig` is still not used, and this file stays
 * Android-free so the harness compiles it in the pure list
 * with plain `kotlinc` on the dev VM.
 *
 * [VERSION_NAME] is only the fallback for the (practically
 * impossible) case where the package query fails or reports
 * nothing; the harness pins it equal to the Gradle
 * declaration so even the fallback cannot silently go
 * stale. Bump the Gradle declaration and this fallback
 * together. UNVERIFIED-ON-DEVICE.
 */
object QuestBuildInfo {
    const val VERSION_NAME = "0.1.0-M6"

    /**
     * Pure resolution: a reported package version wins
     * (trimmed); null/blank falls back to [VERSION_NAME].
     * Kept Android-free so the harness can pin it directly.
     */
    fun resolve(reported: String?): String =
        reported?.trim()?.takeIf { it.isNotEmpty() }
            ?: VERSION_NAME

    /**
     * The wearer-visible about line (M6 step 909,
     * docs/M6-ABOUT-VERSION.md): the flat login form's
     * subtitle and the VR login panel's line under the
     * LINKPOINT title both show this, fed the same
     * installed package version login sends — so what
     * the wearer reads, what the grid is told, and what
     * Horizon settings show are one identity. Pure, so
     * the harness pins the format and the fallback.
     */
    fun aboutLine(reported: String?): String =
        "Linkpoint Quest " + resolve(reported)
}
