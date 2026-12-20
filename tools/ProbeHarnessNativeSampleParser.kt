package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.SAMPLE_WIRE_FIELD_COUNT
import app.linkpoint.quest.xr.XrSampleKind
import app.linkpoint.quest.xr.parseNativeSample
import java.io.File

/**
 * ProbeHarness section 607 (M6 step 553)
 * lives in its own file, like sections
 * 332-606. UNVERIFIED-ON-DEVICE.
 *
 * The native sample parser's num() was
 * a bare toDoubleOrNull and the trigger /
 * grip / thumbstick fields read through
 * a bare toFloatOrNull: the "NaN" /
 * "Infinity" spellings and overflowing
 * exponents ("1e999", and "1e39" for the
 * Float fields) parsed into OK facts
 * carrying a non-finite pose or axis,
 * and a huge finite Double past Float
 * range (1e39) narrowed to Infinity in
 * the Float consumers downstream. The
 * native fields are OpenXR floats, so
 * non-finite and past-Float-range
 * numbers now refuse the whole sample
 * as malformed; ordinary samples parse
 * bit-for-bit.
 * Docs: docs/M6-NATIVE-SAMPLE-PARSER.md.
 */
internal fun nativeSampleParserChecks(
    seed: File,
) {
    // --- 607. M6, native sample parser
    // numbers, step 553
    // (docs/M6-NATIVE-SAMPLE-PARSER.md).
    fun goodRaw(): Array<String> {
        val raw = Array(SAMPLE_WIRE_FIELD_COUNT) { "0.000000" }
        raw[0] = "OK"
        raw[1] = ""
        raw[2] = ""
        raw[3] = "123456789"
        // Gaze: valid flag + pose.
        raw[4] = "1"
        raw[5] = "0.100000"
        raw[6] = "1.600000"
        raw[7] = "-0.200000"
        raw[11] = "1.000000"
        // Controllers: grip/aim valid
        // flags, trigger, grip value.
        raw[12] = "1"
        raw[20] = "1"
        raw[28] = "0.250000"
        raw[29] = "0.500000"
        raw[30] = "1"
        raw[38] = "1"
        raw[46] = "0.750000"
        raw[47] = "1.000000"
        // Hands: valid flags; joint flag
        // fields are ints, not doubles.
        raw[48] = "1"
        raw[157] = "1"
        for (j in 0 until 26) {
            raw[52 + 4 * j] = "0"
            raw[161 + 4 * j] = "0"
        }
        raw[49] = "0.200000"
        // Body: valid flag.
        raw[266] = "1"
        for (i in 0 until 13) {
            raw[274 + 8 * i] = "0"
        }
        raw[268] = "1.000000"
        // Touch tail: stick axes + buttons.
        raw[371] = "-0.500000"
        raw[372] = "0.500000"
        raw[373] = "0"
        raw[374] = "0.250000"
        raw[375] = "-0.250000"
        raw[376] = "0"
        return raw
    }
    fun refused(index: Int, value: String): Boolean {
        val raw = goodRaw()
        raw[index] = value
        val facts = parseNativeSample(raw)
        return facts.kind == XrSampleKind.ERROR &&
            facts.timestampNs == 0L &&
            !facts.gaze.valid &&
            !facts.leftController.grip.valid &&
            facts.leftController.trigger == 0f &&
            !facts.leftHand.valid &&
            !facts.body.valid
    }
    check("NaN spelling in pose fields refuses the sample") {
        // Gaze position, hand joint, body
        // joint orientation.
        refused(5, "NaN") && refused(49, "NaN") &&
            refused(270, "NaN")
    }
    check("Infinity spellings refuse the sample") {
        // Gaze orientation, wrist
        // orientation, body joint position.
        refused(8, "Infinity") &&
            refused(153, "-Infinity") &&
            refused(267, "Infinity")
    }
    check("overflowing and past-Float-range doubles refuse") {
        // "1e999" parses to Infinity, not
        // to a parse failure; 1e39 is a
        // finite Double that narrows to
        // Infinity as a Float.
        refused(6, "1e999") &&
            refused(13, "-1e999") &&
            refused(5, "1e39") &&
            refused(268, "-3.5e38")
    }
    check("non-finite trigger and grip refuse the sample") {
        // The Float fields accept the same
        // spellings, and "1e39" parses to
        // Infinity as a Float.
        refused(28, "NaN") &&
            refused(29, "Infinity") &&
            refused(46, "-Infinity") &&
            refused(47, "1e39")
    }
    check("non-finite thumbstick refuses, tail named") {
        refused(371, "NaN") &&
            refused(375, "Infinity") &&
            refused(374, "1e999") &&
            run {
                val raw = goodRaw()
                raw[372] = "NaN"
                parseNativeSample(raw).reason
                    .contains("left touch tail")
            }
    }
    check("garbage tokens still refuse the sample") {
        // Including the lowercase spellings
        // std::to_string would print for a
        // native NaN/inf.
        refused(5, "abc") && refused(5, "") &&
            refused(5, "nan") && refused(28, "inf") &&
            refused(371, "-inf")
    }
    check("ordinary sample parses bit-for-bit") {
        val facts = parseNativeSample(goodRaw())
        facts.kind == XrSampleKind.OK &&
            facts.timestampNs == 123456789L &&
            facts.gaze.valid &&
            facts.gaze.position.contentEquals(
                doubleArrayOf(0.1, 1.6, -0.2),
            ) &&
            facts.gaze.orientation.contentEquals(
                doubleArrayOf(0.0, 0.0, 0.0, 1.0),
            ) &&
            facts.leftController.trigger == 0.25f &&
            facts.leftController.gripValue == 0.5f &&
            facts.rightController.trigger == 0.75f &&
            facts.rightController.gripValue == 1.0f &&
            facts.leftController.thumbstickX == -0.5f &&
            facts.leftController.thumbstickY == 0.5f &&
            facts.rightController.thumbstickX == 0.25f &&
            facts.rightController.thumbstickY == -0.25f &&
            facts.leftHand.valid &&
            facts.leftHand.joints.size == 26 &&
            facts.leftHand.joints[0].position[0] == 0.2 &&
            facts.body.valid &&
            facts.body.joints.size == 13
    }
    check("Float-range boundary still parses exactly") {
        // Exactly Float.MAX_VALUE (both
        // signs) in a Double field and a
        // Float field, in the wire's %f
        // form (step 581); a
        // subnormal-tiny float prints as
        // "0.000000" on that wire.
        val raw = goodRaw()
        raw[5] = "340282346638528859811704183484516925440.000000"
        raw[6] = "-340282346638528859811704183484516925440.000000"
        raw[7] = "0.000000"
        raw[28] = "340282346638528859811704183484516925440.000000"
        val facts = parseNativeSample(raw)
        facts.kind == XrSampleKind.OK &&
            facts.gaze.position[0] ==
            Float.MAX_VALUE.toDouble() &&
            facts.gaze.position[1] ==
            -Float.MAX_VALUE.toDouble() &&
            facts.gaze.position[2] == 0.0 &&
            facts.leftController.trigger ==
            Float.MAX_VALUE
    }
}
