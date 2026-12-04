package app.linkpoint.quest

/**
 * The shell's own stamped build version, sent as the login
 * `version` so the grid sees the real build, not the trunk
 * fallback (`ViewerIdentity.VERSION`).
 *
 * Kept in sync with `versionName` in `app/build.gradle.kts` by
 * hand — the harness asserts the two match
 * (`tools/ProbeHarness.kt`, "build version in sync"), because a
 * drifted constant would silently misidentify the shell to the
 * grid. Bump both together; `BuildConfig` is not used here so
 * the activity still verifies with plain `kotlinc` against
 * `android.jar` on the dev VM.
 */
object QuestBuildInfo {
    const val VERSION_NAME = "0.1.0-M1"
}
