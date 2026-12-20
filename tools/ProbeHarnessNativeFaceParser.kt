package app.linkpoint.quest.tools

import app.linkpoint.core.tracking.FaceDataSource
import app.linkpoint.core.tracking.FaceExpression
import app.linkpoint.quest.xr.FACE_WIRE_FIELD_COUNT
import app.linkpoint.quest.xr.FaceSample
import app.linkpoint.quest.xr.XrFaceKind
import app.linkpoint.quest.xr.parseNativeFaceSample
import java.io.File

/**
 * ProbeHarness section 608 (M6 step 554)
 * lives in its own file, like sections
 * 332-607. UNVERIFIED-ON-DEVICE.
 *
 * The native face parser read its 70
 * weights and 2 confidences through a
 * bare toFloatOrNull: the "NaN" /
 * "Infinity" spellings and overflowing
 * exponents ("1e39") parsed into OK
 * facts with the valid flag standing.
 * A NaN weight survives the 0..1 clamp
 * and poisons the smoother for every
 * later frame; an Infinity clamps to an
 * invented maximum. Non-finite numbers
 * now refuse the whole sample as
 * malformed; ordinary samples parse
 * bit-for-bit.
 * Docs: docs/M6-NATIVE-FACE-PARSER.md.
 */
internal fun nativeFaceParserChecks(
    seed: File,
) {
    // --- 608. M6, native face parser
    // numbers, step 554
    // (docs/M6-NATIVE-FACE-PARSER.md).
    fun goodRaw(): Array<String> {
        val raw = Array(FACE_WIRE_FIELD_COUNT) { "0.000000" }
        raw[0] = "OK"
        raw[1] = ""
        raw[2] = ""
        raw[3] = "123456789"
        raw[4] = "1"
        raw[5] = "VISUAL"
        raw[6] = "0.250000"
        raw[6 + FaceExpression.COUNT - 1] = "0.750000"
        raw[6 + FaceExpression.COUNT] = "0.900000"
        raw[6 + FaceExpression.COUNT + 1] = "0.800000"
        return raw
    }
    fun refused(index: Int, value: String): Boolean {
        val raw = goodRaw()
        raw[index] = value
        val facts = parseNativeFaceSample(raw)
        return facts.kind == XrFaceKind.ERROR &&
            facts.timestampNs == 0L &&
            !facts.valid &&
            facts.weights.size == FaceExpression.COUNT &&
            facts.weights.all { it == 0f } &&
            facts.confidences.size ==
            FaceSample.CONFIDENCE_COUNT &&
            facts.confidences.all { it == 0f }
    }
    check("NaN spelling in weights refuses the sample") {
        refused(6, "NaN") &&
            refused(6 + 35, "NaN") &&
            refused(6 + FaceExpression.COUNT - 1, "NaN")
    }
    check("Infinity spellings in weights refuse the sample") {
        refused(6, "Infinity") &&
            refused(6 + 1, "-Infinity")
    }
    check("overflowing exponents in weights refuse") {
        // "1e39" / "1e999" parse to Infinity
        // as a Float, not to a parse failure.
        refused(6, "1e39") &&
            refused(6 + 2, "-1e999")
    }
    check("non-finite confidences refuse, field named") {
        refused(6 + FaceExpression.COUNT, "NaN") &&
            refused(6 + FaceExpression.COUNT + 1, "Infinity") &&
            refused(6 + FaceExpression.COUNT, "1e39") &&
            run {
                val raw = goodRaw()
                raw[6 + FaceExpression.COUNT + 1] = "NaN"
                parseNativeFaceSample(raw).reason
                    .contains("confidence 1")
            }
    }
    check("garbage tokens still refuse the sample") {
        // Including the lowercase spellings
        // std::to_string would print for a
        // native NaN/inf.
        refused(6, "abc") && refused(6, "") &&
            refused(6, "nan") &&
            refused(6 + FaceExpression.COUNT, "inf")
    }
    check("ordinary sample parses bit-for-bit") {
        val facts = parseNativeFaceSample(goodRaw())
        facts.kind == XrFaceKind.OK &&
            facts.timestampNs == 123456789L &&
            facts.valid &&
            facts.dataSource == FaceDataSource.VISUAL &&
            facts.weights[0] == 0.25f &&
            facts.weights[FaceExpression.COUNT - 1] == 0.75f &&
            facts.confidences.contentEquals(
                floatArrayOf(0.9f, 0.8f),
            )
    }
    check("finite out-of-range still parses for downstream clamp") {
        val raw = goodRaw()
        raw[6] = "1.500000"
        raw[7] = "-0.500000"
        raw[6 + FaceExpression.COUNT] = "2.000000"
        val facts = parseNativeFaceSample(raw)
        facts.kind == XrFaceKind.OK &&
            facts.weights[0] == 1.5f &&
            facts.weights[1] == -0.5f &&
            facts.confidences[0] == 2.0f
    }
    check("Float-range boundary still parses exactly") {
        val raw = goodRaw()
        // The wire's %f form (step 581);
        // a subnormal-tiny weight prints
        // as "0.000000" on that wire.
        raw[6] = "340282346638528859811704183484516925440.000000"
        raw[7] = "-340282346638528859811704183484516925440.000000"
        raw[8] = "0.000000"
        val facts = parseNativeFaceSample(raw)
        facts.kind == XrFaceKind.OK &&
            facts.weights[0] == Float.MAX_VALUE &&
            facts.weights[1] == -Float.MAX_VALUE &&
            facts.weights[2] == 0f
    }
}
