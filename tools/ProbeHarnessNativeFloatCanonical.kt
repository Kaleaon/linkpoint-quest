package app.linkpoint.quest.tools

import app.linkpoint.core.tracking.FaceExpression
import app.linkpoint.quest.xr.FACE_WIRE_FIELD_COUNT
import app.linkpoint.quest.xr.SAMPLE_WIRE_FIELD_COUNT
import app.linkpoint.quest.xr.XrFaceKind
import app.linkpoint.quest.xr.XrFrameKind
import app.linkpoint.quest.xr.XrSampleKind
import app.linkpoint.quest.xr.parseNativeFaceSample
import app.linkpoint.quest.xr.parseNativeFrameViews
import app.linkpoint.quest.xr.parseNativeSample
import java.io.File

/**
 * ProbeHarness section 635 (M6 step 581)
 * lives in its own file, like sections
 * 332-634. UNVERIFIED-ON-DEVICE.
 *
 * Survey: native-wire float parsing,
 * the float twin of step 580's native
 * integers. Unsafe: every float field
 * the JNI side sends is std::to_string
 * (the %f form — optional minus, no
 * leading zeros, exactly six fraction
 * digits) but the frame / sample / face
 * parsers read them with toDoubleOrNull
 * / toFloatOrNull, which accept "0.5",
 * "1", "+1.000000", ".500000", "1e0",
 * hex floats, "1.0f", and padded
 * whitespace — wire no honest native
 * side sent aliasing a head pose, a
 * trigger value, or a face weight.
 * Exact or absent now: shared
 * parseNativeDoubleOrNull /
 * parseNativeFloatOrNull at the four
 * float sites; the finite / Float-range
 * checks (steps 552-554) stand behind
 * them. The harness fixtures that used
 * shorthand decimals now spell the wire
 * form. Safe, left: grid wire / login /
 * user-typed numbers, stored numbers
 * (579), native integers (580).
 * Shell-owned only, no SEAM.
 * Docs: docs/M6-NATIVE-FLOAT-CANONICAL.md.
 */
internal fun nativeFloatCanonicalChecks(
    seed: File,
) {
    // --- 635. M6, native float
    // canonical form, step 581
    // (docs/M6-NATIVE-FLOAT-CANONICAL.md).
    fun viewsRaw(): Array<String> {
        val fields = mutableListOf("OK", "", "", "2")
        fields += listOf(
            "0.000000", "1.660000", "0.000000",
            "0.000000", "0.000000", "0.000000",
            "1.000000", "3",
        )
        fields += listOf(
            "-0.032000", "0.000000", "0.000000",
            "0.000000", "0.000000", "0.000000",
            "1.000000", "-0.800000", "0.800000",
            "0.800000", "-0.800000", "3",
        )
        fields += listOf(
            "0.032000", "0.000000", "0.000000",
            "0.000000", "0.000000", "0.000000",
            "1.000000", "-0.800000", "0.800000",
            "0.800000", "-0.800000", "3",
        )
        return fields.toTypedArray()
    }
    fun viewsRefused(index: Int, value: String): Boolean {
        val raw = viewsRaw()
        raw[index] = value
        val facts = parseNativeFrameViews(raw)
        return facts.kind == XrFrameKind.ERROR &&
            facts.views.isEmpty()
    }
    check("native views canonical floats parse exact") {
        val facts = parseNativeFrameViews(viewsRaw())
        facts.kind == XrFrameKind.OK &&
            facts.headPosition[1] == 1.66 &&
            facts.views[0].position[0] == -0.032 &&
            facts.views[1].fov.angleLeft == -0.8
    }
    check("native views shorthand and exponent refused") {
        viewsRefused(5, "1.66") &&
            viewsRefused(5, "1.66000") &&
            viewsRefused(5, "1.6600000") &&
            viewsRefused(12, "-3.2e-2") &&
            viewsRefused(10, "1")
    }
    check("native views signed padded hex refused") {
        viewsRefused(5, "+1.660000") &&
            viewsRefused(5, "01.660000") &&
            viewsRefused(5, " 1.660000") &&
            viewsRefused(5, "1.660000 ") &&
            viewsRefused(10, "0x1.0p0") &&
            viewsRefused(10, "1.000000f") &&
            viewsRefused(4, ".000000")
    }
    check("native views negative zero canonical, huge refused") {
        val raw = viewsRaw()
        raw[4] = "-0.000000"
        val facts = parseNativeFrameViews(raw)
        facts.kind == XrFrameKind.OK &&
            facts.headPosition[0].toRawBits() ==
            (-0.0).toRawBits() &&
            viewsRefused(
                5,
                "9999999999999999999999999999999999999999.000000",
            )
    }
    fun faceRaw(): Array<String> {
        val raw = Array(FACE_WIRE_FIELD_COUNT) { "0.000000" }
        raw[0] = "OK"
        raw[1] = ""
        raw[2] = ""
        raw[3] = "123456789"
        raw[4] = "1"
        raw[5] = "VISUAL"
        raw[6] = "0.250000"
        raw[6 + FaceExpression.COUNT] = "0.900000"
        raw[6 + FaceExpression.COUNT + 1] = "0.800000"
        return raw
    }
    check("native face canonical exact, shorthand refused") {
        val good = parseNativeFaceSample(faceRaw())
        val raw = faceRaw()
        raw[6] = "0.25"
        val bad = parseNativeFaceSample(raw)
        val raw2 = faceRaw()
        raw2[6 + FaceExpression.COUNT] = "+0.900000"
        good.kind == XrFaceKind.OK &&
            good.weights[0] == 0.25f &&
            bad.kind == XrFaceKind.ERROR &&
            parseNativeFaceSample(raw2).kind ==
            XrFaceKind.ERROR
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
        raw[29] = "0.250000"
        raw[30] = "1"
        raw[38] = "1"
        raw[48] = "1"
        raw[157] = "1"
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
    check("native sample canonical exact, trigger shorthand refused") {
        val good = parseNativeSample(sampleRaw())
        val raw = sampleRaw()
        raw[28] = "0.5"
        val bad = parseNativeSample(raw)
        good.kind == XrSampleKind.OK &&
            good.leftController.trigger == 0.5f &&
            bad.kind == XrSampleKind.ERROR
    }
    check("native sample pose exponent and stick shorthand refused") {
        val raw = sampleRaw()
        raw[6] = "1.66e0"
        val raw2 = sampleRaw()
        raw2[371] = "-0.5"
        parseNativeSample(raw).kind ==
            XrSampleKind.ERROR &&
            parseNativeSample(raw2).kind ==
            XrSampleKind.ERROR
    }
    check("native float sources exact or absent") {
        fun read(path: String) = File(seed, path).readText()
        val base = "app/src/main/kotlin/app/linkpoint/quest/xr/"
        val helper = read(base + "NativeWireNumbers.kt")
        val parsers = listOf(
            "NativeXrFrame.kt",
            "NativeXrSample.kt",
            "NativeXrFace.kt",
        ).map { read(base + it) }
        "fun parseNativeDoubleOrNull(" in helper &&
            "fun parseNativeFloatOrNull(" in helper &&
            parsers.all {
                ".toDoubleOrNull()" !in it &&
                    ".toFloatOrNull()" !in it
            } &&
            parsers.all {
                "parseNativeDoubleOrNull(" in it ||
                    "parseNativeFloatOrNull(" in it
            }
    }
}
