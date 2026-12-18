package app.linkpoint.quest.tools

import app.linkpoint.core.tracking.FaceDataSource
import app.linkpoint.core.tracking.FaceExpression
import app.linkpoint.core.tracking.FaceWeights
import app.linkpoint.core.tracking.Provenance
import app.linkpoint.quest.xr.FaceFrame
import app.linkpoint.quest.xr.XrFaceKind
import app.linkpoint.quest.xr.XrFaceSampleFacts
import java.io.File

/**
 * ProbeHarness section 551 (M6 step 497)
 * lives in its own file, like sections
 * 332-550. UNVERIFIED-ON-DEVICE.
 *
 * Step 495 redacted the expression
 * channels, but FaceWeights' own word
 * still printed the smile channel
 * verbatim, and FaceFrame nested it; the
 * raw XrFaceSampleFacts word carried the
 * weight and confidence arrays. Face
 * weights are never logged or reported.
 * All three now stand redacted. No check
 * claims a capture ran.
 * Docs: docs/M6-FACE-WEIGHTS-SECRET-TOSTRING.md.
 */
internal fun faceWeightsSecretToStringChecks(seed: File) {
    // --- 551. M6, face weights secret
    // toString, step 497
    // (docs/M6-FACE-WEIGHTS-SECRET-TOSTRING.md).
    val raw = FloatArray(FaceExpression.COUNT)
    raw[FaceExpression.LIP_CORNER_PULLER_L.index] = 0.31415f
    raw[FaceExpression.LIP_CORNER_PULLER_R.index] = 0.31415f
    val weights = FaceWeights(
        raw, isValid = true,
        dataSource = FaceDataSource.VISUAL,
        provenance = Provenance.TRACKED,
    )
    check("weights word hides the smile channel") {
        val word = weights.toString()
        !word.contains("0.31") && !word.contains("smile=")
    }
    check("weights word stands redacted, provenance stays") {
        weights.toString() ==
            "FaceWeights(valid=true, source=VISUAL, " +
            "provenance=TRACKED, weights=<redacted>)"
    }
    check("weight values still reach their fields") {
        weights.weight(FaceExpression.LIP_CORNER_PULLER_L) == 0.31415f &&
            weights.expressionState().smile == 0.31415f
    }
    val frame = FaceFrame(
        weights, floatArrayOf(0.27182f, 0.16180f), 2_000_000_000L,
    )
    check("face frame word hides weights and confidences") {
        val word = frame.toString()
        listOf("0.31415", "0.27182", "0.16180")
            .none { word.contains(it) }
    }
    check("face frame word stands redacted, time stays") {
        frame.toString() ==
            "FaceFrame(weights=<redacted>, " +
            "confidences=<redacted>, sampledAtNs=2000000000)"
    }
    check("frame values still reach their fields") {
        frame.weights == weights &&
            frame.confidences[0] == 0.27182f
    }
    val facts = XrFaceSampleFacts(
        kind = XrFaceKind.OK, reason = "", xrResult = 0,
        timestampNs = 3_000_000_000L, valid = true,
        dataSource = FaceDataSource.VISUAL,
        weights = raw, confidences = floatArrayOf(0.27182f, 0.16180f),
    )
    check("sample facts word hides the arrays") {
        val word = facts.toString()
        listOf("0.31415", "0.27182", "0.16180")
            .none { word.contains(it) }
    }
    check("sample facts word stands redacted, kind stays") {
        val word = facts.toString()
        word.contains("kind=OK") &&
            word.contains("weights=<redacted>") &&
            word.contains("confidences=<redacted>") &&
            word.contains("timestampNs=3000000000")
    }
    check("sample values still reach their fields") {
        facts.weights[FaceExpression.LIP_CORNER_PULLER_L.index] == 0.31415f &&
            facts.confidences[1] == 0.16180f
    }
    check("invalid sample word stands redacted") {
        XrFaceSampleFacts.INVALID.toString()
            .contains("weights=<redacted>")
    }
    check("neutral weights word stands redacted") {
        FaceWeights.NEUTRAL.toString()
            .contains("weights=<redacted>")
    }
    check("all three words are overridden in source") {
        val tracking = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/core/tracking/FaceTracking.kt",
        ).readText()
        val sampler = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/xr/FaceSampler.kt",
        ).readText()
        val native = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/xr/NativeXrFace.kt",
        ).readText()
        tracking.contains("weights=<redacted>)\"") &&
            !tracking.contains("smile=\${") &&
            sampler.contains("FaceFrame(weights=<redacted>") &&
            native.contains("weights=<redacted>, confidences=<redacted>")
    }
}
