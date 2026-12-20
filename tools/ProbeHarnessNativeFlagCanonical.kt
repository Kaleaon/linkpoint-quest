package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.SAMPLE_WIRE_FIELD_COUNT
import app.linkpoint.quest.xr.XrFrameKind
import app.linkpoint.quest.xr.XrLoaderKind
import app.linkpoint.quest.xr.XrSampleKind
import app.linkpoint.quest.xr.parseNativeFrameWait
import app.linkpoint.quest.xr.parseNativeProbe
import app.linkpoint.quest.xr.parseNativeSample
import java.io.File

/**
 * ProbeHarness section 636 (M6 step 582)
 * lives in its own file, like sections
 * 332-635. UNVERIFIED-ON-DEVICE.
 *
 * Survey: native-wire flag parsing,
 * the flag twin of steps 580-581's
 * numbers. Unsafe: every two-valued
 * flag the JNI side sends is exactly
 * "1" or "0", but the probe / frame /
 * sample parsers read them as
 * field == "1", so "2", "true", "",
 * " 1", or "0.000000" silently
 * aliased false — a real not-render,
 * an invalid gaze / controller /
 * hand / body pose, an unknown
 * extension list — instead of the
 * malformed result every other
 * garbage field produces (the face
 * sample's valid flag already
 * refused). Exact or malformed now:
 * shared parseNativeFlagOrNull at
 * the three parsers. Safe, left:
 * tri-state capture flags ("1" / "0"
 * / "" = unknown, documented, never
 * a guessed boolean), packed flag
 * masks (557), stored booleans
 * (strict). Shell-owned, no SEAM.
 * Docs: docs/M6-NATIVE-FLAG-CANONICAL.md.
 */
internal fun nativeFlagCanonicalChecks(
    seed: File,
) {
    // --- 636. M6, native flag
    // canonical form, step 582
    // (docs/M6-NATIVE-FLAG-CANONICAL.md).
    fun probeRefused(value: String): Boolean {
        val facts = parseNativeProbe(
            arrayOf(
                "PRESENT", "Meta XR", "Quest Pro",
                "XR_EXT_eye_gaze_interaction",
                value, "", "0",
            ),
        )
        return facts.kind ==
            XrLoaderKind.LOADER_MISSING &&
            !facts.extensionsKnown &&
            facts.extensions.isEmpty() &&
            "Malformed" in facts.reason
    }
    check("native probe canonical flags exact") {
        val known = parseNativeProbe(
            arrayOf(
                "PRESENT", "Meta XR", "Quest Pro",
                "XR_EXT_eye_gaze_interaction",
                "1", "", "0",
            ),
        )
        val unknown = parseNativeProbe(
            arrayOf("ABSENT", "", "", "", "0", "no", "-51"),
        )
        known.kind == XrLoaderKind.PRESENT &&
            known.extensionsKnown &&
            unknown.kind == XrLoaderKind.ABSENT &&
            !unknown.extensionsKnown
    }
    check("native probe flag aliases refused") {
        probeRefused("2") && probeRefused("true") &&
            probeRefused("") && probeRefused(" 1") &&
            probeRefused("01") && probeRefused("-0")
    }
    fun waitRefused(value: String): Boolean {
        val facts = parseNativeFrameWait(
            arrayOf("OK", value, "123456789", "13888889", "", ""),
        )
        return facts.kind ==
            XrFrameKind.LOADER_MISSING &&
            !facts.shouldRender &&
            "Malformed" in facts.reason
    }
    check("native frame canonical flags exact") {
        val render = parseNativeFrameWait(
            arrayOf("OK", "1", "123456789", "13888889", "", ""),
        )
        val skip = parseNativeFrameWait(
            arrayOf("OK", "0", "123456789", "13888889", "", ""),
        )
        render.kind == XrFrameKind.OK &&
            render.shouldRender &&
            skip.kind == XrFrameKind.OK &&
            !skip.shouldRender
    }
    check("native frame flag aliases refused") {
        waitRefused("2") && waitRefused("true") &&
            waitRefused("") && waitRefused("1 ") &&
            waitRefused("0.000000")
    }
    fun sampleRaw(): Array<String> {
        val raw = Array(SAMPLE_WIRE_FIELD_COUNT) { "0.000000" }
        raw[0] = "OK"
        raw[1] = ""
        raw[2] = ""
        raw[3] = "123456789"
        raw[4] = "1"
        raw[6] = "1.660000"
        raw[11] = "1.000000"
        raw[12] = "1"
        raw[20] = "1"
        raw[28] = "0.500000"
        raw[30] = "0"
        raw[38] = "0"
        raw[48] = "1"
        raw[157] = "0"
        for (j in 0 until 26) {
            raw[52 + 4 * j] = "0"
            raw[161 + 4 * j] = "0"
        }
        raw[266] = "1"
        for (i in 0 until 13) {
            raw[274 + 8 * i] = "0"
        }
        raw[373] = "0"
        raw[376] = "0"
        return raw
    }
    fun sampleRefused(index: Int, value: String): Boolean {
        val raw = sampleRaw()
        raw[index] = value
        val facts = parseNativeSample(raw)
        return facts.kind == XrSampleKind.ERROR &&
            !facts.gaze.valid && !facts.body.valid
    }
    check("native sample canonical flags exact") {
        val facts = parseNativeSample(sampleRaw())
        facts.kind == XrSampleKind.OK &&
            facts.gaze.valid &&
            facts.leftController.grip.valid &&
            !facts.rightController.grip.valid &&
            facts.leftHand.valid &&
            !facts.rightHand.valid &&
            facts.body.valid &&
            facts.body.joints.values.none { it.valid }
    }
    check("native sample pose flag aliases refused") {
        // Gaze, grip, aim.
        sampleRefused(4, "2") &&
            sampleRefused(12, "true") &&
            sampleRefused(20, "")
    }
    check("native sample hand body flag aliases refused") {
        // Hand, body, one body joint.
        sampleRefused(48, " 1") &&
            sampleRefused(266, "01") &&
            sampleRefused(274, "0.000000")
    }
    check("native flag sources exact or malformed") {
        fun read(path: String) = File(seed, path).readText()
        val base = "app/src/main/kotlin/app/linkpoint/quest/xr/"
        val helper = read(base + "NativeWireNumbers.kt")
        val parsers = listOf(
            "NativeXrProbe.kt",
            "NativeXrFrame.kt",
            "NativeXrSample.kt",
        ).map { read(base + it) }
        "fun parseNativeFlagOrNull(" in helper &&
            parsers.all { "parseNativeFlagOrNull(" in it } &&
            parsers.none { "== \"1\"" in it }
    }
}
