package app.linkpoint.quest.tools

import app.linkpoint.core.scene.Vec3
import app.linkpoint.quest.session.mediaVolumeStepped
import app.linkpoint.quest.xr.VrSitState
import app.linkpoint.quest.xr.formatSitOffset
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 625 (M6 step 571)
 * lives in its own file, like sections
 * 332-624. UNVERIFIED-ON-DEVICE.
 *
 * Survey: the shell tenths conversions
 * (* 10f into an Int) left after steps
 * 569-570. Genuinely unsafe: the sit
 * camera offset formatter — its offsets
 * are the grid's unbounded wire floats,
 * so a component past ~2.1e8 m saturated
 * roundToInt() to a guessed 214748364.7
 * (the negative side's abs(Int.MIN_VALUE)
 * stayed negative and broke the text),
 * and past Float.MAX/10 the scaling
 * overflowed to infinity, whose
 * roundToInt() throws on the status line
 * the formatter promises never to crash.
 * And the media volume step: a finite
 * current past ~2.1e8 saturated the
 * tenths and a step up wrapped past
 * Int.MAX_VALUE, silencing the face; a
 * huge step count wrapped the same way
 * from an ordinary current. Safe, left
 * alone: the audio-settings level/step
 * (stored volumes load-clamped 0..1 with
 * NaN defaulted, step 569), the media
 * scale percent (bounded 0..100), the
 * volume percent lines (fed the clamped
 * stepped volume), the media position
 * label (producer bounded by Int ms).
 * Shell-owned only, no SEAM entry.
 * Docs: docs/M6-TENTHS-SATURATION.md.
 */
internal fun tenthsSaturationChecks(
    seed: File,
) {
    // --- 625. M6, tenths saturation,
    // step 571 (docs/M6-TENTHS-SATURATION.md).
    check("sit offset ordinary exact") {
        formatSitOffset(Vec3(-1.26f, -0.04f, 12.34f)) ==
            "-1.3 0.0 12.3" &&
            formatSitOffset(Vec3(0f, 1.25f, 0.5f)) ==
            "0.0 1.3 0.5" &&
            formatSitOffset(
                Vec3(200_000_000f, -200_000_000f, 0f),
            ) == "200000000.0 -200000000.0 0.0"
    }
    check("sit offset non-finite refuses") {
        formatSitOffset(
            Vec3(Float.NaN, Float.POSITIVE_INFINITY, 0f),
        ) == "? ? 0.0" &&
            formatSitOffset(
                Vec3(Float.NEGATIVE_INFINITY, 1f, 2f),
            ) == "? 1.0 2.0"
    }
    check("sit offset saturation refuses guessed tenths") {
        formatSitOffset(Vec3(300_000_000f, 0f, 0f)) ==
            "? 0.0 0.0" &&
            formatSitOffset(Vec3(-300_000_000f, 0f, 0f)) ==
            "? 0.0 0.0" &&
            formatSitOffset(Vec3(1.0e20f, -1.0e20f, 3f)) ==
            "? ? 3.0"
    }
    check("sit offset scaling overflow never throws") {
        formatSitOffset(
            Vec3(1.0e38f, -1.0e38f, Float.MAX_VALUE),
        ) == "? ? ?" &&
            formatSitOffset(
                Vec3(-Float.MAX_VALUE, 0.5f, 0f),
            ) == "? 0.5 0.0"
    }
    check("sit camera line carries refused offsets whole") {
        val seat = UUID.fromString(
            "44444444-4444-4444-4444-444444444444",
        )
        val s = VrSitState.EMPTY
            .withTouchedObject(seat, 4242L)
            .afterSitOnObject(seat, 4242L)
            .withSitConfirmed(
                Vec3(1.0e38f, 1f, 0.5f),
                Vec3(2f, -300_000_000f, 1f),
                false,
            )
        s.cameraLine ==
            "SIT CAMERA EYE ? 1.0 0.5 AT 2.0 ? 1.0"
    }
    check("media volume step ordinary exact") {
        mediaVolumeStepped(1f, -1) == 0.9f &&
            mediaVolumeStepped(0.95f, 1) == 1f &&
            mediaVolumeStepped(0f, -1) == 0f &&
            mediaVolumeStepped(0.30000004f, 1) == 0.4f &&
            mediaVolumeStepped(2f, -1) == 1f &&
            mediaVolumeStepped(Float.NaN, 1) == null &&
            mediaVolumeStepped(Float.POSITIVE_INFINITY, -1) == null
    }
    check("media volume step huge current clamps, never wraps") {
        mediaVolumeStepped(300_000_000f, 1) == 1f &&
            mediaVolumeStepped(300_000_000f, -1) == 1f &&
            mediaVolumeStepped(-300_000_000f, -1) == 0f &&
            mediaVolumeStepped(-300_000_000f, 1) == 0f &&
            mediaVolumeStepped(1.0e38f, 1) == 1f &&
            mediaVolumeStepped(-1.0e38f, -1) == 0f
    }
    check("media volume step huge step count clamps") {
        mediaVolumeStepped(0.5f, Int.MAX_VALUE) == 1f &&
            mediaVolumeStepped(0.5f, Int.MIN_VALUE) == 0f &&
            mediaVolumeStepped(0f, Int.MAX_VALUE) == 1f &&
            run {
                fun read(path: String) = File(seed, path).readText()
                val base = "app/src/main/kotlin/app/linkpoint/quest/"
                "scaled >= 2147483648f" in
                    read(base + "xr/VrSit.kt") &&
                    "scaled >= 2147483648f" in
                    read(base + "session/MediaControls.kt") &&
                    "round(scaled).toLong()" in
                    read(base + "session/MediaControls.kt")
            }
    }
}
