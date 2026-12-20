package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.XrFrameKind
import app.linkpoint.quest.xr.parseNativeFrameViews
import java.io.File

/**
 * ProbeHarness section 606 (M6 step 552)
 * lives in its own file, like sections
 * 332-605. UNVERIFIED-ON-DEVICE.
 *
 * The native frame views parser's num()
 * was a bare toDoubleOrNull: the "NaN" /
 * "Infinity" spellings and overflowing
 * exponents ("1e999") parsed into OK
 * facts carrying a non-finite pose/FOV,
 * and a huge finite value past Float
 * range (1e39) narrowed to Infinity in
 * the Float consumers downstream. The
 * native fields are OpenXR floats
 * widened to Double, so non-finite and
 * past-Float-range numbers now refuse
 * the whole frame as malformed;
 * ordinary frames parse bit-for-bit.
 * Docs: docs/M6-NATIVE-FRAME-PARSER.md.
 */
internal fun nativeFrameParserChecks(
    seed: File,
) {
    // --- 606. M6, native frame parser
    // numbers, step 552
    // (docs/M6-NATIVE-FRAME-PARSER.md).
    fun goodRaw(): Array<String> {
        val fields = mutableListOf("OK", "", "", "2")
        fields += listOf(
            "0.000000", "0.000000", "0.000000",
            "0.000000", "0.000000", "0.000000", "1.000000", "3",
        )
        fields += listOf(
            "-0.032000", "0.000000", "0.000000",
            "0.000000", "0.000000", "0.000000", "1.000000",
            "-0.800000", "0.800000", "0.800000", "-0.800000", "3",
        )
        fields += listOf(
            "0.032000", "0.000000", "0.000000",
            "0.000000", "0.000000", "0.000000", "1.000000",
            "-0.800000", "0.800000", "0.800000", "-0.800000", "3",
        )
        return fields.toTypedArray()
    }
    fun refused(index: Int, value: String): Boolean {
        val raw = goodRaw()
        raw[index] = value
        val facts = parseNativeFrameViews(raw)
        return facts.kind == XrFrameKind.ERROR &&
            facts.views.isEmpty() &&
            !facts.headPositionValid &&
            !facts.headOrientationValid
    }
    check("NaN spelling in head position refuses the frame") {
        refused(4, "NaN") && refused(10, "NaN")
    }
    check("Infinity spellings refuse the frame") {
        // Head orientation, view position,
        // view FOV — both signs.
        refused(7, "Infinity") &&
            refused(12, "-Infinity") &&
            refused(19, "Infinity")
    }
    check("overflowing exponent refuses the frame") {
        // "1e999" parses to Infinity, not
        // to a parse failure.
        refused(5, "1e999") &&
            refused(18, "-1e999") &&
            refused(31, "1e400")
    }
    check("finite past Float range refuses the frame") {
        // 1e39 is a finite Double that
        // narrows to Infinity as a Float;
        // 3.5e38 is just past Float.MAX.
        refused(4, "1e39") &&
            refused(13, "-3.5e38") &&
            refused(27, "3.5e38")
    }
    check("garbage tokens still refuse the frame") {
        // Including the lowercase spellings
        // std::to_string would print for a
        // native NaN/inf.
        refused(4, "abc") && refused(4, "") &&
            refused(4, "nan") && refused(4, "inf") &&
            refused(4, "-inf")
    }
    check("ordinary frame parses bit-for-bit") {
        val facts = parseNativeFrameViews(goodRaw())
        facts.kind == XrFrameKind.OK &&
            facts.views.size == 2 &&
            facts.headPosition.contentEquals(
                doubleArrayOf(0.0, 0.0, 0.0),
            ) &&
            facts.headOrientation.contentEquals(
                doubleArrayOf(0.0, 0.0, 0.0, 1.0),
            ) &&
            facts.views[0].position.contentEquals(
                doubleArrayOf(-0.032, 0.0, 0.0),
            ) &&
            facts.views[1].position.contentEquals(
                doubleArrayOf(0.032, 0.0, 0.0),
            ) &&
            facts.views[0].fov.angleLeft == -0.8 &&
            facts.views[1].fov.angleRight == 0.8 &&
            facts.headPositionValid &&
            facts.headOrientationValid &&
            facts.views.all {
                it.positionValid && it.orientationValid
            }
    }
    check("Float-range boundary still parses exactly") {
        // Exactly Float.MAX_VALUE (both
        // signs) and a large ordinary
        // value, in the wire's %f form
        // (step 581); a subnormal-tiny
        // float prints as "0.000000" on
        // that wire, so zero is what
        // arrives.
        val raw = goodRaw()
        raw[4] = "340282346638528859811704183484516925440.000000"
        raw[5] = "-340282346638528859811704183484516925440.000000"
        raw[6] = "1000000015047466219876688855040.000000"
        raw[12] = "0.000000"
        val facts = parseNativeFrameViews(raw)
        facts.kind == XrFrameKind.OK &&
            facts.headPosition[0] ==
            Float.MAX_VALUE.toDouble() &&
            facts.headPosition[1] ==
            -Float.MAX_VALUE.toDouble() &&
            facts.headPosition[2] == 1e30f.toDouble() &&
            facts.views[0].position[0] == 0.0
    }
    check("one bad field refuses the whole frame, named") {
        // A bad second-view FOV returns no
        // partial first view, and the
        // reason names the field.
        val raw = goodRaw()
        raw[31] = "NaN"
        val facts = parseNativeFrameViews(raw)
        facts.kind == XrFrameKind.ERROR &&
            facts.views.isEmpty() &&
            facts.reason.contains("view 1 fov")
    }
}
