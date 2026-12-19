package app.linkpoint.quest.tools

import app.linkpoint.core.tracking.FaceExpressionState
import app.linkpoint.core.tracking.TrackedPose
import app.linkpoint.quest.xr.GazePose
import app.linkpoint.quest.xr.SolvedFrame
import java.io.File

/**
 * ProbeHarness section 549 (M6 step 495)
 * lives in its own file, like sections
 * 332-548. UNVERIFIED-ON-DEVICE.
 *
 * Steps 490-494 redacted the login,
 * crossing, region and form types. The
 * capture types were still exposed:
 * GazePose's generated toString printed
 * the gaze yaw and pitch (and SolvedFrame
 * nests it), and FaceExpressionState's
 * printed every expression channel —
 * against the never-logged rule both
 * files state. Both now stand redacted.
 * No check claims a capture ran.
 * Docs: docs/M6-GAZE-FACE-SECRET-TOSTRING.md.
 */
internal fun gazeFaceSecretToStringChecks(seed: File) {
    // --- 549. M6, gaze / face secret
    // toString, step 495
    // (docs/M6-GAZE-FACE-SECRET-TOSTRING.md).
    val gaze = GazePose(0.31415f, -0.27182f)
    check("gaze word hides the yaw and pitch") {
        !gaze.toString().contains("0.31415") &&
            !gaze.toString().contains("0.27182")
    }
    check("gaze word stands both redacted") {
        gaze.toString() ==
            "GazePose(yaw=<redacted>, pitch=<redacted>)"
    }
    check("gaze values still reach their fields") {
        gaze.yaw == 0.31415f && gaze.pitch == -0.27182f
    }
    check("copied gaze word hides the values") {
        val copied = gaze.copy(yaw = 0.16180f)
        copied.yaw == 0.16180f &&
            !copied.toString().contains("0.16180")
    }
    check("solved frame word hides the nested gaze") {
        val frame = SolvedFrame(
            TrackedPose(1_000_000_000L, emptyMap()),
            gaze,
            1_000_000_000L,
        )
        !frame.toString().contains("0.31415") &&
            frame.toString().contains("gaze=<redacted:true>")
    }
    val face = FaceExpressionState(
        browRaise = 0.11111f,
        browLower = 0.22222f,
        eyesClosed = 0.33333f,
        jawDrop = 0.44444f,
        smile = 0.55555f,
        lipPucker = 0.66666f,
        cheekPuff = 0.77777f,
        tongueOut = 0.88888f,
    )
    check("face word hides every channel") {
        val word = face.toString()
        listOf(
            "0.11111", "0.22222", "0.33333", "0.44444",
            "0.55555", "0.66666", "0.77777", "0.88888",
        ).none { word.contains(it) }
    }
    check("face word stands every channel redacted") {
        val word = face.toString()
        word.contains("browRaise=<redacted>") &&
            word.contains("eyesClosed=<redacted>") &&
            word.contains("smile=<redacted>") &&
            word.contains("tongueOut=<redacted>")
    }
    check("face values still reach their fields") {
        face.smile == 0.55555f && face.jawDrop == 0.44444f
    }
    check("neutral face word stands redacted") {
        FaceExpressionState.NEUTRAL.toString()
            .contains("smile=<redacted>")
    }
    check("both words are overridden in source") {
        val capture = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/xr/CaptureSampler.kt",
        ).readText()
        val tracking = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/core/tracking/FaceTracking.kt",
        ).readText()
        capture.contains("GazePose(yaw=<redacted>") &&
            tracking.contains("FaceExpressionState(browRaise=<redacted>")
    }
}
